<div align="center">

# LootFlow (Yokotate)

**Personal & Couple Zero-Based Financial Planning Platform with a Dual-Lens Architecture**

[🇺🇸 English](#english) · [🇧🇷 Português (BR)](#português-br)

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-brightgreen)
![React](https://img.shields.io/badge/React-19-61DAFB)
![TypeScript](https://img.shields.io/badge/TypeScript-7.0-3178C6)
![Vite](https://img.shields.io/badge/Vite-8.4-646CFF)
![Tailwind CSS](https://img.shields.io/badge/Tailwind%20CSS-4.3-06B6D4)
![PixiJS](https://img.shields.io/badge/PixiJS-8.23-E91E63)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Flyway-336791)
![Redis](https://img.shields.io/badge/Redis-Cache-DC382D)
![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)

</div>

---

## <a id="english"></a>🇺🇸 English

### Overview

**LootFlow (Yokotate)** is a couple-focused personal finance and budgeting platform built around **Zero-Based Budgeting (ZBB)** and a **Dual-Lens UI**:

- **Executive Mode (Financial Cockpit):** A direct, analytical HTML/DOM-only interface structured across three time horizons—**Present** (daily purchasing power, envelope burn rates, triage queue, partner settlement balance), **Future** (due-date radar, committed installments, end-of-month projection, goal timelines), and **Past** (budget vs. actual, anomaly alerts, searchable consolidated ledger). No Canvas, WebGL, or pixel-art assets are loaded in this mode.
- **Tycoon Mode (Tokyo Pixel Art City):** An isometric pixel-art city (`32x32` / `64x64`, `image-rendering: pixelated`) driven asynchronously by domain events. Each partner manages an isolated personal district linked by an intercity railway to a shared **Metropolitan Plaza** representing the Shared Vault and joint megaprojects.

---

### Core Capabilities

- **Multi-Tenancy & Shared Vault:** Strict per-user data isolation (`tenant_id`), temporary invite codes for couple pairing, hybrid Shared Vault (shared goals + joint expenses with 50/50 or income-proportional splitting).
- **Multi-Currency & Flexible Cycles:** Native support for foreign-currency accounts (e.g., USD contractor payouts) with automatic conversion to base currency (`BRL`) on receipt date, plus calendar-month or manual *"Paid today"* cycle triggers with automatic balance rollover.
- **Universal Installment Tracking:** Supports Credit Card, PIX, and Boleto installments—committing the full amount upfront against total available limit/reserved cash while deducting only each monthly slice from the corresponding month's budget.
- **Idempotent Data Ingestion & Triage:** Real-time Open Finance webhooks (Pluggy / Belvo) verified via `HMAC-SHA256`, async `.ofx` / `.csv` batch imports, deterministic deduplication hashing, and a `PENDING_REVIEW` triage queue with customizable auto-approval rules.
- **"What-If" Simulation Engine:** 3–24 month cash-flow projections, compound-interest actuarial calculator (net return vs. inflation), and real-time goal sensitivity analysis.
- **Tokyo Pixel Art Tycoon Engine:** District overload states (`STABLE`, `OVERLOAD`, `COLLAPSE`), progression eras, urban buildings mapped to accounting buckets, day/night cycles, financial weather (`CLEAR_SKY`, `LOFI_RAIN`, `BLACKOUT_FOG`), rationing decrees, and cargo train animations for vault contributions.
- **Security, Auditability & Privacy:** `AES-256-GCM` encryption at rest for banking credentials/tokens, JPA `@Version` optimistic locking, strictly *append-only* financial ledger (reversals instead of physical deletes), Redis-cached telemetry (`GET /api/v1/city/state`), and LGPD JSON export & anonymization.

---

### Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Back-end (`api/`)** | Java 21, Spring Boot 4.2.0, Spring Security, OAuth2 Client, Spring Data JPA, Spring Data Redis, Flyway, PostgreSQL, Lombok, Actuator, Testcontainers |
| **Front-end (`app/`)** | React 19, TypeScript, Vite 8, Tailwind CSS 4, PixiJS 8 (lazy-loaded), TanStack Query, Zustand, Lucide Icons |

---

### Repository Structure

```text
Yokotate/
├── api/                 # Spring Boot 4.2.0 (Java 21) REST API & domain core
├── app/                 # Vite + React + TypeScript Dual-Lens web client
├── LICENSE              # MIT License
└── README.md            # Project documentation (EN / PT-BR)
```

---

### Getting Started

#### Prerequisites
- **Java 21** (or use the included Maven Wrapper `./mvnw`)
- **Node.js 20+** and **npm**
- **Docker** (for local PostgreSQL / Redis or Testcontainers)

#### 1. Back-end (`api/`)
```bash
cd api
./mvnw spring-boot:run
```
*(Run tests with `./mvnw test`)*

#### 2. Front-end (`app/`)
```bash
cd app
npm install
npm run dev
```
The Vite dev server runs at `http://localhost:5173` and proxies `/api` requests to `http://localhost:8080`.

To build for production:
```bash
cd app
npm run build
```

---

### License

Licensed under the [MIT License](./LICENSE) — Copyright (c) 2026 Hosz.

---
---

## <a id="português-br"></a>🇧🇷 Português (BR)

### Visão Geral

O **LootFlow (Yokotate)** é uma plataforma de planejamento e gestão financeira pessoal voltada para casais, baseada na metodologia de **Orçamento Base Zero (OBZ)** e estruturada sobre uma **Arquitetura de Duplo Modo (Dual-Lens UI)**:

- **Modo Executivo (Cockpit Financeiro):** Interface analítica renderizada exclusivamente em HTML/DOM nativos (sem Canvas, WebGL ou tilesets), organizada em três horizontes temporais: **Presente** (poder de compra diário, *burn rate* dos envelopes, fila de triagem e balanço do casal), **Futuro** (radar de vencimentos, parcelas comprometidas, projeção de fechamento e linha do tempo de metas) e **Passado** (realizado vs. orçado, variação de despesas e extrato consolidado).
- **Modo Tycoon (Cidade em Pixel Art):** Representação isométrica inspirada em Tóquio (`32x32` / `64x64`, `image-rendering: pixelated`) atualizada assincronamente por eventos de domínio. Cada parceiro possui seu distrito individual isolado, conectado por linha férrea a uma **Praça Central Metropolitana** compartilhada (Cofre Conjunto e megaprojetos).

---

### Principais Funcionalidades

- **Multi-Tenancy e Cofre Conjunto Híbrido:** Isolamento estrito de contas pessoais (`tenant_id`), vínculo de casal por código de convite temporário, metas compartilhadas com liquidação física e rateio automático (50/50 ou proporcional à renda) com saldo líquido de acerto.
- **Multi-Moeda e Ciclos Flexíveis:** Suporte nativo a contas em moeda estrangeira (ex.: recebimentos PJ em USD) com conversão para a moeda-base (`BRL`) na data do recebimento, além de ciclo mensal padrão ou gatilho manual (*"Recebi hoje"*) com *rollover* automático das sobras para o futuro.
- **Parcelamentos Universais:** Suporte a compras parceladas no **Cartão de Crédito**, **PIX Parcelado** e **Boleto Parcelado** — comprometendo o valor total imediatamente no limite/saldo bloqueado da conta, enquanto abate no orçamento de cada mês apenas a parcela devida naquele ciclo.
- **Ingestão Idempotente e Fila de Triagem:** Webhooks em tempo real via Open Finance (Pluggy / Belvo) validados por `HMAC-SHA256`, importação assíncrona de `.ofx` e `.csv`, deduplicação determinística por hash e fila `PENDING_REVIEW` com regras opcionais de auto-aprovação.
- **Motor de Simulação "What-If":** Projeções de fluxo de caixa (3 a 24 meses), calculadora atuarial de juros compostos (descontando inflação) e análise de sensibilidade de metas.
- **Motor Tycoon (Tóquio Pixel Art):** Cálculo isolado de sobrecarga (`ESTÁVEL`, `SOBRECARGA`, `COLAPSO`), progressão de eras, construções vinculadas a categorias financeiras, ciclo dia/noite, clima financeiro (`Céu Limpo`, `Chuva Lofi`, `Blackout/Nevoeiro`), decretos de racionamento e trem de carga ao aportar no cofre.
- **Segurança, Auditabilidade e LGPD:** Criptografia `AES-256-GCM` em repouso para credenciais/tokens, bloqueio otimista `@Version`, livro-razão (*ledger*) estritamente *append-only* (estornos em vez de exclusão física), telemetria em cache Redis (`GET /api/v1/city/state`) e rotina LGPD de exportação em JSON e anonimização.

---

### Stack Tecnológica

| Camada | Tecnologias |
| :--- | :--- |
| **Back-end (`api/`)** | Java 21, Spring Boot 4.2.0, Spring Security, OAuth2 Client, Spring Data JPA, Spring Data Redis, Flyway, PostgreSQL, Lombok, Actuator, Testcontainers |
| **Front-end (`app/`)** | React 19, TypeScript, Vite 8, Tailwind CSS 4, PixiJS 8 (carregamento *lazy*), TanStack Query, Zustand, Lucide Icons |

---

### Estrutura do Repositório

```text
Yokotate/
├── api/                 # API REST e núcleo contábil em Spring Boot 4.2.0 (Java 21)
├── app/                 # Cliente web Dual-Lens em Vite + React + TypeScript
├── LICENSE              # Licença MIT
└── README.md            # Documentação do projeto (EN / PT-BR)
```

---

### Como Executar

#### Pré-requisitos
- **Java 21** (ou utilize o Maven Wrapper `./mvnw`)
- **Node.js 20+** e **npm**
- **Docker** (para PostgreSQL / Redis locais ou Testcontainers)

#### 1. Back-end (`api/`)
```bash
cd api
./mvnw spring-boot:run
```
*(Execute os testes com `./mvnw test`)*

#### 2. Front-end (`app/`)
```bash
cd app
npm install
npm run dev
```
O servidor de desenvolvimento Vite roda em `http://localhost:5173` com proxy de `/api` para `http://localhost:8080`.

Para gerar o build de produção:
```bash
cd app
npm run build
```

---

### Licença

Distribuído sob a [Licença MIT](./LICENSE) — Copyright (c) 2026 Hosz.
