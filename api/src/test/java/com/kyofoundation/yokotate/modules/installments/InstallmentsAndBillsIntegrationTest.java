package com.kyofoundation.yokotate.modules.installments;

import com.kyofoundation.yokotate.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class InstallmentsAndBillsIntegrationTest {

    private static final String SYSTEM_LEISURE_CATEGORY_ID = "10000000-0000-0000-0000-000000000006";
    private static final String SYSTEM_FIXED_CATEGORY_ID = "10000000-0000-0000-0000-000000000001";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @Test
    void deveComprometerTotalELiquidarParcelasCartaoPixBoletoEContasRecorrentes() throws Exception {
        String token = registerUser("inst." + UUID.randomUUID() + "@yokotate.test", "203.0.113.40");

        LocalDate today = LocalDate.now();
        LocalDate cycleStart = today.withDayOfMonth(1);
        LocalDate cycleEnd = today.withDayOfMonth(today.lengthOfMonth());
        LocalDate currentMonthPurchase = cycleStart;

        // 1. Cria cartão de crédito (limite 5000 BRL) e conta corrente (saldo 2000 BRL)
        MvcResult cardRes = mockMvc.perform(post("/api/v1/accounts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Cartão Black",
                                  "accountType": "CREDIT_CARD",
                                  "currency": "BRL",
                                  "creditCard": {
                                    "creditLimitCents": 500000,
                                    "closingDay": 28,
                                    "dueDay": 5
                                  }
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String cardId = jsonMapper.readTree(cardRes.getResponse().getContentAsString()).get("id").asString();

        MvcResult checkingRes = mockMvc.perform(post("/api/v1/accounts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Conta PIX",
                                  "accountType": "CHECKING",
                                  "currency": "BRL",
                                  "initialBalanceCents": 200000
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String checkingId = jsonMapper.readTree(checkingRes.getResponse().getContentAsString()).get("id").asString();

        // 2. Abre ciclo OBZ do mês corrente com renda de 3000 BRL alocada
        mockMvc.perform(post("/api/v1/budget/cycles/open")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cycleMode": "CALENDAR_MONTH",
                                  "startsAt": "%s",
                                  "endsAt": "%s"
                                }
                                """.formatted(cycleStart, cycleEnd)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/ledger/entries")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "accountId": "%s",
                                  "entryType": "INCOME",
                                  "amountCents": 300000,
                                  "description": "Salário Mensal"
                                }
                                """.formatted(checkingId)))
                .andExpect(status().isCreated());

        // Saldo da conta corrente agora é 5000 BRL (2000 + 3000)
        mockMvc.perform(put("/api/v1/envelopes/allocation")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fixedSurvivalCents": 150000,
                                  "reserveDefenseCents": 50000,
                                  "freeLeisureCents": 100000
                                }
                                """))
                .andExpect(status().isOk());

        // 3. Compra no Cartão de Crédito de 1000 BRL em 3x (333.34 + 333.33 + 333.33)
        mockMvc.perform(post("/api/v1/installments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "accountId": "%s",
                                  "paymentMethod": "CREDIT_CARD",
                                  "categoryId": "%s",
                                  "description": "Console Retro",
                                  "originalTotalCents": 100000,
                                  "totalInstallments": 3,
                                  "purchaseDate": "%s"
                                }
                                """.formatted(cardId, SYSTEM_LEISURE_CATEGORY_ID, currentMonthPurchase)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items.length()").value(3))
                .andExpect(jsonPath("$.items[0].amountCents").value(33334))
                .andExpect(jsonPath("$.items[1].amountCents").value(33333));

        // Limite comprometido imediatamente no total (1000 BRL), disponível cai para 4000 BRL
        mockMvc.perform(get("/api/v1/accounts/" + cardId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.creditCard.committedFutureCents").value(100000))
                .andExpect(jsonPath("$.creditCard.availableLimitCents").value(400000));

        mockMvc.perform(get("/api/v1/accounts/" + cardId + "/statements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));

        // 4. PIX Parcelado de 600 BRL em 2x (300 BRL cada) na conta corrente
        MvcResult pixPlanRes = mockMvc.perform(post("/api/v1/installments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "accountId": "%s",
                                  "paymentMethod": "PIX_INSTALLMENT",
                                  "categoryId": "%s",
                                  "description": "Curso Japonês",
                                  "originalTotalCents": 60000,
                                  "totalInstallments": 2,
                                  "purchaseDate": "%s",
                                  "firstDueDate": "%s"
                                }
                                """.formatted(checkingId, SYSTEM_LEISURE_CATEGORY_ID, currentMonthPurchase, currentMonthPurchase)))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode pixPlanJson = jsonMapper.readTree(pixPlanRes.getResponse().getContentAsString());
        String firstPixItemId = pixPlanJson.get("items").get(0).get("id").asString();

        // Saldo reservado = 600 BRL (60000); saldo livre = 5000 - 600 = 4400 BRL (440000)
        mockMvc.perform(get("/api/v1/accounts/" + checkingId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentBalanceCents").value(500000))
                .andExpect(jsonPath("$.reservedForInstallmentsCents").value(60000))
                .andExpect(jsonPath("$.freeBalanceCents").value(440000));

        // RN05: No ciclo atual (FREE_LEISURE), pre_committed = 33334 (cartão) + 30000 (pix) = 63334
        MvcResult cycleBeforeSettle = mockMvc.perform(get("/api/v1/budget/cycles/current")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode freeLeisureBefore = findBucket(cycleBeforeSettle, "FREE_LEISURE");
        assertThat(freeLeisureBefore.get("preCommittedInstallmentsCents").asLong()).isEqualTo(63334L);

        // 5. Liquida a 1ª parcela do PIX Parcelado (PROJECTED -> POSTED)
        mockMvc.perform(post("/api/v1/installments/items/" + firstPixItemId + "/settle")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("POSTED"))
                .andExpect(jsonPath("$.ledgerEntryId").isNotEmpty());

        // Reliquidar a mesma parcela retorna 409 Conflict
        mockMvc.perform(post("/api/v1/installments/items/" + firstPixItemId + "/settle")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isConflict());

        // Saldo físico cai 300 BRL (4700 BRL), reserva cai 300 BRL (300 BRL), saldo livre permanece 4400 BRL!
        mockMvc.perform(get("/api/v1/accounts/" + checkingId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentBalanceCents").value(470000))
                .andExpect(jsonPath("$.reservedForInstallmentsCents").value(30000))
                .andExpect(jsonPath("$.freeBalanceCents").value(440000));

        // No envelope FREE_LEISURE, spent += 30000 e pre_committed -= 30000 (sem contagem dupla)
        MvcResult cycleAfterSettle = mockMvc.perform(get("/api/v1/budget/cycles/current")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode freeLeisureAfter = findBucket(cycleAfterSettle, "FREE_LEISURE");
        assertThat(freeLeisureAfter.get("spentCents").asLong()).isEqualTo(30000L);
        assertThat(freeLeisureAfter.get("preCommittedInstallmentsCents").asLong()).isEqualTo(33334L);

        // 6. Abertura do ciclo do próximo mês herda automaticamente parcelas projetadas (RN05: 33333 + 30000 = 63333)
        LocalDate nextMonthStart = cycleStart.plusMonths(1);
        LocalDate nextMonthEnd = nextMonthStart.withDayOfMonth(nextMonthStart.lengthOfMonth());
        MvcResult nextCycleRes = mockMvc.perform(post("/api/v1/budget/cycles/open")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cycleMode": "CALENDAR_MONTH",
                                  "startsAt": "%s",
                                  "endsAt": "%s"
                                }
                                """.formatted(nextMonthStart, nextMonthEnd)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode freeLeisureNext = findBucket(nextCycleRes, "FREE_LEISURE");
        assertThat(freeLeisureNext.get("preCommittedInstallmentsCents").asLong()).isEqualTo(63333L);

        // 7. CRUD e liquidação de conta agendada recorrente (MONTHLY)
        MvcResult billRes = mockMvc.perform(post("/api/v1/bills")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoryId": "%s",
                                  "description": "Internet Fibra",
                                  "amountCents": 15000,
                                  "currency": "BRL",
                                  "dueDate": "%s",
                                  "recurrence": "MONTHLY"
                                }
                                """.formatted(SYSTEM_FIXED_CATEGORY_ID, today.plusDays(5))))
                .andExpect(status().isCreated())
                .andReturn();
        String billId = jsonMapper.readTree(billRes.getResponse().getContentAsString()).get("id").asString();

        mockMvc.perform(post("/api/v1/bills/" + billId + "/settle")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "accountId": "%s"
                                }
                                """.formatted(checkingId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SETTLED"))
                .andExpect(jsonPath("$.settledLedgerEntryId").isNotEmpty());

        // Próxima recorrência mensal deve estar pendente (2 itens da 2ª parcela pix + internet próximo mês = 2 PENDING)
        mockMvc.perform(get("/api/v1/bills?status=PENDING")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    private JsonNode findBucket(MvcResult result, String bucketName) throws Exception {
        JsonNode envelopes = jsonMapper.readTree(result.getResponse().getContentAsString()).get("envelopes");
        for (JsonNode env : envelopes) {
            if (bucketName.equals(env.get("bucketType").asString())) {
                return env;
            }
        }
        throw new AssertionError("Envelope não encontrado: " + bucketName);
    }

    private String registerUser(String email, String ip) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .with(req -> {
                            req.setRemoteAddr(ip);
                            return req;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "YokotateStrong#2026",
                                  "displayName": "Tester Installments"
                                }
                                """.formatted(email)))
                .andExpect(status().isCreated())
                .andReturn();
        return jsonMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asString();
    }
}
