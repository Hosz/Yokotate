package com.kyofoundation.yokotate.modules.fx;

import com.kyofoundation.yokotate.common.config.FxProperties;
import com.kyofoundation.yokotate.common.exception.BadRequestException;
import com.kyofoundation.yokotate.modules.fx.support.BcbPtaxClient;
import com.kyofoundation.yokotate.modules.fx.support.FxArithmeticSupport;
import com.kyofoundation.yokotate.modules.fx.validator.ExchangeRateValidator;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExchangeRateAndPtaxTest {

    private final ExchangeRateValidator validator = new ExchangeRateValidator();
    private final FxArithmeticSupport arithmeticSupport = new FxArithmeticSupport();

    @Test
    void deveConverterValoresComPrecisaoEPrevenirOverflow() {
        long brlCents = arithmeticSupport.convertCents(100_00L, new BigDecimal("5.43210000"));
        assertThat(brlCents).isEqualTo(543_21L);

        assertThatThrownBy(() -> arithmeticSupport.convertCents(Long.MAX_VALUE, new BigDecimal("2.0")))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> arithmeticSupport.convertCents(0L, new BigDecimal("5.0")))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void deveBloquearHostsNaoAutorizadosNaPoliticaAntiSsrfEValidarMoedas() {
        assertThat(validator.normalizeAndValidateCurrency(" usd ")).isEqualTo("USD");
        assertThatThrownBy(() -> validator.normalizeAndValidateCurrency("XXX9"))
                .isInstanceOf(BadRequestException.class);

        assertThatThrownBy(() -> validator.validateDistinctCurrenciesAndRate("BRL", "BRL", BigDecimal.ONE))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.validateDistinctCurrenciesAndRate("USD", "BRL", BigDecimal.ZERO))
                .isInstanceOf(BadRequestException.class);

        assertThatThrownBy(() -> validator.validatePtaxBaseUri("http://169.254.169.254/latest/meta-data"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.validatePtaxBaseUri("http://olinda.bcb.gov.br/odata"))
                .isInstanceOf(BadRequestException.class);
        assertThat(validator.validatePtaxBaseUri("https://olinda.bcb.gov.br/olinda/servico/PTAX/versao/v1/odata"))
                .hasHost("olinda.bcb.gov.br");
    }

    @Test
    void deveParsearCotacaoPtaxValidaERejeitarQuandoDesabilitado() {
        BcbPtaxClient disabledClient = new BcbPtaxClient(
                new FxProperties(false, "https://olinda.bcb.gov.br/olinda/servico/PTAX/versao/v1/odata", 3),
                validator,
                JsonMapper.builder().build()
        );

        assertThatThrownBy(() -> disabledClient.fetchLatestPurchaseRateToBrl("USD"))
                .isInstanceOf(BadRequestException.class);

        String sampleResponse = """
                {
                  "value": [
                    { "cotacaoCompra": 5.7123, "cotacaoVenda": 5.7129 }
                  ]
                }
                """;
        assertThat(disabledClient.parseCotacaoCompra(sampleResponse))
                .isEqualByComparingTo("5.71230000");
    }
}
