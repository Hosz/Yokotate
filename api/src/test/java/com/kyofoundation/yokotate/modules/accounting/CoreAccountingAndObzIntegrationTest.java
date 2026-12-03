package com.kyofoundation.yokotate.modules.accounting;

import com.kyofoundation.yokotate.TestcontainersConfiguration;
import com.kyofoundation.yokotate.modules.accounts.entity.Account;
import com.kyofoundation.yokotate.modules.accounts.repository.AccountRepository;
import com.kyofoundation.yokotate.modules.budget.entity.Envelope;
import com.kyofoundation.yokotate.modules.budget.repository.EnvelopeRepository;
import com.kyofoundation.yokotate.modules.ledger.service.LedgerPostingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class CoreAccountingAndObzIntegrationTest {

    private static final String SYSTEM_LEISURE_CATEGORY_ID = "10000000-0000-0000-0000-000000000006";
    private static final String SYSTEM_FIXED_CATEGORY_ID = "10000000-0000-0000-0000-000000000001";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private EnvelopeRepository envelopeRepository;

    @Autowired
    private LedgerPostingService ledgerPostingService;

    @Test
    void deveExecutarCicloObzMultiMoedaRolloverProtecaoReservaETriggerImutavel() throws Exception {
        String tokenA = registerUser("obz.a." + UUID.randomUUID() + "@yokotate.test", "203.0.113.30");
        String tokenB = registerUser("obz.b." + UUID.randomUUID() + "@yokotate.test", "203.0.113.31");

        // 1. Seed de categorias de sistema e proteção contra alteração
        mockMvc.perform(get("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7));

        mockMvc.perform(delete("/api/v1/categories/" + SYSTEM_LEISURE_CATEGORY_ID)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isForbidden());

        MvcResult customCatRes = mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Cafeteria Especial",
                                  "envelopeBucket": "FREE_LEISURE",
                                  "urbanBuildingType": "IZAKAYA_ARCADE"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String customCategoryId = jsonMapper.readTree(customCatRes.getResponse().getContentAsString())
                .get("id").asString();

        // 2. Registro de cotação USD -> BRL
        mockMvc.perform(post("/api/v1/fx/rates")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fromCurrency": "USD",
                                  "toCurrency": "BRL",
                                  "rate": 5.50000000,
                                  "quotedAt": "2026-12-01T10:00:00Z"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.source").value("MANUAL"));

        // 3. Criação de contas USD e BRL
        MvcResult usdAccRes = mockMvc.perform(post("/api/v1/accounts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Conta PJ USD",
                                  "accountType": "CHECKING",
                                  "currency": "USD",
                                  "initialBalanceCents": 0
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String usdAccountId = jsonMapper.readTree(usdAccRes.getResponse().getContentAsString()).get("id").asString();

        MvcResult brlAccRes = mockMvc.perform(post("/api/v1/accounts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Conta Corrente BRL",
                                  "accountType": "CHECKING",
                                  "currency": "BRL",
                                  "initialBalanceCents": 500000
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String brlAccountId = jsonMapper.readTree(brlAccRes.getResponse().getContentAsString()).get("id").asString();

        // Anti-BOLA: Tenant B não acessa conta nem categoria customizada do Tenant A
        mockMvc.perform(get("/api/v1/accounts/" + brlAccountId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/v1/categories/" + customCategoryId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // 4. Gatilho "Recebi hoje" + entrada de receita USD convertida para BRL (1000 USD -> 5500 BRL)
        mockMvc.perform(post("/api/v1/budget/cycles/payout-today")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cycleMode").value("PAYOUT_TRIGGERED"))
                .andExpect(jsonPath("$.payoutDeclaredAt").isNotEmpty());

        mockMvc.perform(post("/api/v1/ledger/entries")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "accountId": "%s",
                                  "entryType": "INCOME",
                                  "amountCents": 100000,
                                  "description": "Invoice PJ Dezembro"
                                }
                                """.formatted(usdAccountId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.originalAmountCents").value(100000))
                .andExpect(jsonPath("$.originalCurrency").value("USD"))
                .andExpect(jsonPath("$.baseAmountCents").value(550000));

        // 5. Alocação OBZ nos 3 envelopes (2500 fixos, 2000 reserva, 1000 lazer = 5500 BRL)
        mockMvc.perform(put("/api/v1/envelopes/allocation")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fixedSurvivalCents": 250000,
                                  "reserveDefenseCents": 200000,
                                  "freeLeisureCents": 100000
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.receivedIncomeCents").value(550000))
                .andExpect(jsonPath("$.unallocatedIncomeCents").value(0))
                .andExpect(jsonPath("$.dailyBuyingPowerCents").isNumber());

        // 6. RN01: Estouro em FREE_LEISURE (gasto de 1200 BRL > 1000 BRL) jamais debita RESERVE_DEFENSE
        MvcResult expenseRes = mockMvc.perform(post("/api/v1/ledger/entries")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "accountId": "%s",
                                  "categoryId": "%s",
                                  "entryType": "EXPENSE",
                                  "amountCents": 120000,
                                  "description": "Jantar fora"
                                }
                                """.formatted(brlAccountId, SYSTEM_LEISURE_CATEGORY_ID)))
                .andExpect(status().isCreated())
                .andReturn();
        String expenseEntryId = jsonMapper.readTree(expenseRes.getResponse().getContentAsString())
                .get("id").asString();

        MvcResult currentCycleRes = mockMvc.perform(get("/api/v1/budget/cycles/current")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dailyBuyingPowerCents").value(0))
                .andReturn();

        JsonNode cycleJson = jsonMapper.readTree(currentCycleRes.getResponse().getContentAsString());
        UUID currentCycleId = UUID.fromString(cycleJson.get("id").asString());
        List<Envelope> cycleEnvelopes = envelopeRepository
                .findAllByCycleIdAndTenantIdOrderByBucketTypeAsc(currentCycleId,
                        accountRepository.findById(UUID.fromString(brlAccountId)).orElseThrow().getTenantId());
        Envelope reserveEnv = cycleEnvelopes.stream()
                .filter(e -> e.getBucketType().name().equals("RESERVE_DEFENSE"))
                .findFirst().orElseThrow();
        assertThat(reserveEnv.getSpentCents()).isZero();
        assertThat(reserveEnv.getAllocatedCents()).isEqualTo(200_000L);

        // Tentativa explícita de cobrir FREE_LEISURE com RESERVE_DEFENSE é bloqueada (RN01 -> 403)
        mockMvc.perform(post("/api/v1/envelopes/transfer")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fromBucket": "RESERVE_DEFENSE",
                                  "toBucket": "FREE_LEISURE",
                                  "amountCents": 20000
                                }
                                """))
                .andExpect(status().isForbidden());

        // 7. Trigger imutável do Ledger (RNF09) bloqueia UPDATE financeiro e DELETE físico, mas permite LGPD description
        UUID entryUuid = UUID.fromString(expenseEntryId);
        assertThatThrownBy(() -> jdbcTemplate.update(
                "UPDATE ledger_entries SET base_amount_cents = 1 WHERE id = ?", entryUuid
        )).isInstanceOf(DataAccessException.class);

        assertThatThrownBy(() -> jdbcTemplate.update(
                "DELETE FROM ledger_entries WHERE id = ?", entryUuid
        )).isInstanceOf(DataAccessException.class);

        int updatedDesc = jdbcTemplate.update(
                "UPDATE ledger_entries SET description = 'Lançamento anonimizado (LGPD)' WHERE id = ?", entryUuid
        );
        assertThat(updatedDesc).isEqualTo(1);

        // 8. Estorno (REVERSAL) e bloqueio de estorno duplicado
        mockMvc.perform(post("/api/v1/ledger/entries/" + expenseEntryId + "/reverse")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "reason": "Cobrança duplicada"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.entryType").value("REVERSAL"))
                .andExpect(jsonPath("$.direction").value("CREDIT"))
                .andExpect(jsonPath("$.reversedEntryId").value(expenseEntryId));

        mockMvc.perform(post("/api/v1/ledger/entries/" + expenseEntryId + "/reverse")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isConflict());

        // 9. Rollover para novo ciclo fecha ciclo anterior e herda sobras (5500 BRL intocados após estorno)
        mockMvc.perform(post("/api/v1/budget/cycles/open")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "cycleMode": "CALENDAR_MONTH"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.carriedOverFromPreviousCents").value(550000))
                .andExpect(jsonPath("$.status").value("OPEN"));

        // Limpeza extra para validar também despesa em FIXED_SURVIVAL
        mockMvc.perform(post("/api/v1/ledger/entries")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "accountId": "%s",
                                  "categoryId": "%s",
                                  "entryType": "EXPENSE",
                                  "amountCents": 100000,
                                  "description": "Aluguel"
                                }
                                """.formatted(brlAccountId, SYSTEM_FIXED_CATEGORY_ID)))
                .andExpect(status().isCreated());
    }

    @Test
    void deveDetectarConcorrenciaOtimistaViaVersionEmContaSobDisputaSimultanea() throws Exception {
        String token = registerUser("race." + UUID.randomUUID() + "@yokotate.test", "203.0.113.32");

        MvcResult accRes = mockMvc.perform(post("/api/v1/accounts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Conta Concorrente",
                                  "accountType": "CHECKING",
                                  "currency": "BRL",
                                  "initialBalanceCents": 100000
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        UUID accountId = UUID.fromString(jsonMapper.readTree(accRes.getResponse().getContentAsString()).get("id").asString());

        Account staleCopy1 = accountRepository.findById(accountId).orElseThrow();
        Account staleCopy2 = accountRepository.findById(accountId).orElseThrow();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        Callable<Boolean> task1 = () -> {
            ready.countDown();
            start.await();
            staleCopy1.setName("Nome Thread 1");
            accountRepository.saveAndFlush(staleCopy1);
            return true;
        };
        Callable<Boolean> task2 = () -> {
            ready.countDown();
            start.await();
            staleCopy2.setName("Nome Thread 2");
            accountRepository.saveAndFlush(staleCopy2);
            return true;
        };

        Future<Boolean> f1 = pool.submit(task1);
        Future<Boolean> f2 = pool.submit(task2);
        ready.await();
        start.countDown();

        int successes = 0;
        int optimisticConflicts = 0;
        for (Future<Boolean> future : List.of(f1, f2)) {
            try {
                if (Boolean.TRUE.equals(future.get())) {
                    successes++;
                }
            } catch (Exception ex) {
                if (ex.getCause() instanceof OptimisticLockingFailureException) {
                    optimisticConflicts++;
                } else {
                    throw ex;
                }
            }
        }
        pool.shutdown();

        assertThat(successes).isEqualTo(1);
        assertThat(optimisticConflicts).isEqualTo(1);
        assertThat(ledgerPostingService).isNotNull();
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
                                  "displayName": "Tester OBZ"
                                }
                                """.formatted(email)))
                .andExpect(status().isCreated())
                .andReturn();
        return jsonMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asString();
    }
}
