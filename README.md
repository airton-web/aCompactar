# aCompactar

Plugin de compactação de itens de farm e minérios para **Paper 1.21+**, no estilo visual do **aCore** (Small Caps + degradês MiniMessage). Compacta até **1 inventário completo (2304 itens = 36 stacks × 64)** em um único item compactado, pronto para ser vendido de uma vez no **aSell**.

---

## Funcionalidades

- **Até 1 inventário por item (`2304x`):**
  - Agrupa todos os itens elegíveis do inventário e mescla automaticamente itens já compactados do mesmo tipo até o limite configurável (`options.max-per-item: 2304`).
  - Mantém itens especiais do `aFarm` (`afarm:crop_item`) separados de itens comuns e **nunca** compacta ferramentas, sementes ou itens customizados desconhecidos.
- **Menu GUI (`/compactar menu`):**
  - **Auto-Compactar:** alterna a compactação automática periódica (a cada 2 segundos por padrão).
  - **Compactar Agora:** compacta todo o inventário imediatamente.
  - **Descompactar Mão:** extrai o item compactado na mão principal respeitando o espaço livre do inventário.
- **Proteção contra uso acidental:** impede plantar, colocar ou consumir itens compactados.
- **Integração nativa com `aSell` e `aFarm` via PDC.**

---

## Requisitos

- **Java:** 21+
- **Servidor:** Paper 1.21+
- **Integrável com (opcional):** `aFarm` e `aSell`

---

## Comandos e Permissões

| Comando | Aliases | Uso | Permissão | Descrição |
| :--- | :--- | :--- | :--- | :--- |
| `/compactar` | `/comp` | `/compactar` | `acompactar.usar` | Compacta todos os itens elegíveis do inventário. |
| `/compactar menu` | `/comp menu` | `/compactar menu` | `acompactar.usar` | Abre o menu interativo de compactação. |
| `/compactar auto` | `/comp auto` | `/compactar auto` | `acompactar.usar` | Ativa ou desativa o modo Auto-Compactar. |
| `/descompactar` | `/descomp` | `/descompactar` | `acompactar.usar` | Descompacta o item compactado segurado na mão principal. |
| `/acompactar` | — | `/acompactar reload` | `acompactar.admin` | Recarrega `config.yml` e `messages.yml`. |

> `acompactar.usar` vem habilitada por padrão (`default: true`); `acompactar.admin` tem `default: op`.

---

## Integração via PDC (para outros plugins)

Todo item compactado grava as seguintes chaves no `PersistentDataContainer`:

| Chave | Tipo | Descrição |
| :--- | :--- | :--- |
| `acompactar:amount` | `INTEGER` | Quantidade de itens base armazenados em 1 item compactado (até `2304`). |
| `acompactar:source_material` | `STRING` | Nome do `Material` original (ex.: `WHEAT`, `DIAMOND`). |
| `acompactar:crop_item` | `STRING` *(opcional)* | ID da cultura do `aFarm` (`trigo`, `batata`, etc.), quando veio de um drop especial. |

---

## Configuração (`config.yml`)

- **`small-caps.enabled`:** ativa ou desativa a fonte Small Caps.
- **`options.max-per-item`:** limite por item compactado (padrão: `2304`).
- **`options.min-to-compact`:** mínimo de itens para compactar (padrão: `2`).
- **`options.auto-interval-ticks`:** intervalo do auto-compactar em ticks (padrão: `40` = 2s).
- **`compactable-materials`:** lista de materiais comuns permitidos para compactação.
- **`display-names`:** nomes em português exibidos nos itens compactados.

---

## Como compilar

```bash
mvn clean package
```

O JAR gerado ficará em `target/aCompactar.jar`.

---

## Estrutura do Projeto

```text
src/main/java/com/acompactar/
├── ACompactar.java                 # Classe principal
├── commands/CompactCommands.java   # /compactar, /descompactar e /acompactar
├── listener/CompactListener.java   # Proteção contra plantar/colocar/consumir
├── manager/                        # ConfigManager e CompactManager
├── menu/CompactMenu.java           # Menu GUI (/compactar menu)
└── utils/TextUtil.java             # Small Caps + MiniMessage + Hex/Legado
```
