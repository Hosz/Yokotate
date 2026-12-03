package com.kyofoundation.yokotate.modules.fx.support;

import com.kyofoundation.yokotate.common.config.FxProperties;
import com.kyofoundation.yokotate.common.exception.BadRequestException;
import com.kyofoundation.yokotate.modules.fx.validator.ExchangeRateValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Cliente HTTP restrito para consulta oficial BCB PTAX com proteção anti-SSRF
 * (allowlist de host HTTPS, sem redirecionamentos e timeout curto).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BcbPtaxClient {

    private static final ZoneId BCB_ZONE = ZoneId.of("America/Sao_Paulo");
    private static final DateTimeFormatter PTAX_DATE_FORMAT = DateTimeFormatter.ofPattern("MM-dd-yyyy");

    private final FxProperties fxProperties;
    private final ExchangeRateValidator exchangeRateValidator;
    private final JsonMapper jsonMapper;

    public BigDecimal fetchLatestPurchaseRateToBrl(String currencyCode) {
        if (!fxProperties.ptaxEnabled()) {
            throw new BadRequestException("Sincronização automática PTAX está desabilitada neste ambiente.");
        }

        String normalizedCurrency = exchangeRateValidator.normalizeAndValidateCurrency(currencyCode);
        if ("BRL".equals(normalizedCurrency)) {
            return BigDecimal.ONE.setScale(8, RoundingMode.HALF_UP);
        }

        URI validatedBase = exchangeRateValidator.validatePtaxBaseUri(fxProperties.bcbPtaxBaseUrl());
        LocalDate endDate = LocalDate.now(BCB_ZONE);
        LocalDate startDate = endDate.minusDays(7);

        String pathAndQuery = String.format(
                "/CotacaoMoedaPeriodo(moeda=@moeda,dataInicial=@dataInicial,dataFinalCotacao=@dataFinalCotacao)"
                        + "?@moeda='%s'&@dataInicial='%s'&@dataFinalCotacao='%s'"
                        + "&$top=1&$orderby=dataHoraCotacao%%20desc&$format=json",
                normalizedCurrency,
                startDate.format(PTAX_DATE_FORMAT),
                endDate.format(PTAX_DATE_FORMAT)
        );

        URI targetUri = URI.create(validatedBase.toString().replaceAll("/+$", "") + pathAndQuery);
        Duration timeout = Duration.ofSeconds(fxProperties.timeoutSeconds());

        HttpClient client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(timeout)
                .build();

        HttpRequest request = HttpRequest.newBuilder(targetUri)
                .timeout(timeout)
                .GET()
                .header("Accept", "application/json")
                .build();

        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new BadRequestException("Serviço BCB PTAX retornou status inesperado.");
            }
            return parseCotacaoCompra(response.body());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new BadRequestException("Consulta BCB PTAX interrompida.");
        } catch (IOException ex) {
            log.warn("Falha de rede ao consultar BCB PTAX: {}", ex.getClass().getSimpleName());
            throw new BadRequestException("Não foi possível obter cotação PTAX no momento.");
        }
    }

    public BigDecimal parseCotacaoCompra(String rawJson) {
        JsonNode root = jsonMapper.readTree(rawJson);
        JsonNode values = root.get("value");
        if (values == null || !values.isArray() || values.isEmpty()) {
            throw new BadRequestException("Nenhuma cotação PTAX disponível para o período consultado.");
        }
        JsonNode quoteNode = values.get(0).get("cotacaoCompra");
        if (quoteNode == null || !quoteNode.isNumber()) {
            throw new BadRequestException("Formato inesperado na resposta de cotação PTAX.");
        }
        BigDecimal rate = quoteNode.decimalValue();
        if (rate.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Cotação PTAX inválida (não positiva).");
        }
        return rate.setScale(8, RoundingMode.HALF_UP);
    }
}
