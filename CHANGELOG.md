**Full Changelog**: https://github.com/vilmar-classes-tads/LGPDTeam/commits/v0.1.0

# Changelog
Todas as mudanças notáveis deste projeto serão documentadas neste arquivo.
O formato é baseado no [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/) e este projeto adere ao [Versionamento Semântico (SemVer)](https://semver.org/lang/pt-BR/).
---
## [0.1.0] - 2026-11-09
### Título do Release: *Fundação do Sistema: Gestão de Servidores, Editais e Pipeline de CI*
Este é o primeiro release oficial da aplicação **Academy Registry**, consolidando a infraestrutura inicial, o fluxo completo de cadastro de servidores com segurança e validação, a gestão de editais com validação temporal de prazos, além de integração contínua (CI).
### Adicionado
#### Módulo de Servidores (Issue 0)
- **Cadastro Completo de Servidor:**
  - Suporte duplo para cadastro: interface web via formulário HTML (`GET /cadastro` e `POST /cadastro` com `application/x-www-form-urlencoded`) e API REST (`POST /cadastro` com `application/json`).
  - Entidade de domínio `Servidor` e DTOs `CadastroServidorRequest` e `CadastroServidorResponse`.
  - Suporte a dados cadastrais: Nome Completo, CPF, E-mail Institucional, Senha, Campus, Área de Formação, Titulação Acadêmica (`Titulacao`), Nome Social, Sexo (`Sexo`), Currículo Lattes e Telefone.
  - Atribuição automática de perfis padrão no ato do cadastro: Coordenador (`ROLE_COORDENADOR`) e Avaliador (`ROLE_AVALIADOR`).
- **Experiência do Usuário (Web UI):**
  - Retenção de dados preenchidos no formulário e exibição de mensagens de erro específicas por campo quando a validação falhar.
  - Redirecionamento automático (`HTTP 303 See Other`) para a tela de login (`/login`) após o cadastro com sucesso.
  - Tela de login (`GET /login`) com suporte a exibição de banner de confirmação de cadastro.
- **Validações e Regras de Negócio:**
  - `CpfValidator`: validação de obrigatoriedade, formato de 11 dígitos numéricos e garantia de unicidade no sistema.
  - `EmailValidator`: validação de obrigatoriedade, formato de e-mail institucional e garantia de unicidade (insensível a maiúsculas/minúsculas).
  - `SenhaValidator`: exigência de comprimento mínimo de 6 caracteres.
  - Normalização de enums e tratamento centralizado de exceções através de `ValidacaoException` e `ErroResponse`.
- **Persistência em Memória:**
  - Repositório `ServidorRepository` implementando a interface genérica `Repository<Servidor, String>`.
#### Módulo de Editais (Issue 1)
- **Gestão de Editais:**
  - Entidade `Edital` com atributos para título, número, ano, período de submissão e período de avaliação.
  - DTOs dedicados: `EditalRequest` e `EditalResponse`.
  - Camada de serviço `EditalService` com operações de criação, listagem completa, busca por número/ano e atualização de editais.
  - Repositório em memória `EditalRepository` com controle e replicação de instâncias.
- **Validação de Cronograma e Datas:**
  - `EditalValidator`: validação estrita de períodos para impedir inversão temporal (início ≤ fim para submissão e avaliação; início de avaliação compatível com fim de submissão).
  - Validação de unicidade para a combinação de número e ano de edital.
#### Infraestrutura & Integração Contínua (CI)
- **Pipeline de Integração Contínua:**
  - Workflow automatizado do GitHub Actions (`.github/workflows/maven.yml`) acionado em eventos de `push` e `pull_request` nas branches `main`, `develop` e `feature/**`.
 **Estratégia de Branches:**
  - Adoção formal do modelo GitFlow com branch de integração `develop` e branches de features isoladas.
### Segurança
- **Criptografia de Senhas:** Armazenamento seguro de senhas através de hash unidirecional com `BCryptPasswordEncoder` (Spring Security Crypto). Nenhuma senha é persistida em texto puro.
- Ajuste e correção do aviso de pacote padrão (*default package*) na classe principal `Main` do Spring Boot.
- Correção de conflitos de compilação e alinhamento de dependências no `pom.xml`.
---
[0.1.0]: https://github.com/vilmar-classes-tads/LGPDTeam/releases/tag/v0.1.0

## What's Changed
* [feat: update] ajuste do readme para estabelecer o padrão de versiona… by @BorgesNath1 in https://github.com/vilmar-classes-tads/LGPDTeam/pull/6
* Develop by @BorgesNath1 in https://github.com/vilmar-classes-tads/LGPDTeam/pull/7
* [config] iniciando a configuração do repositório com as dependências … by @BorgesNath1 in https://github.com/vilmar-classes-tads/LGPDTeam/pull/9
* Issue 0 1 by @BorgesNath1 in https://github.com/vilmar-classes-tads/LGPDTeam/pull/18
* Issue 0 by @BorgesNath1 in https://github.com/vilmar-classes-tads/LGPDTeam/pull/19
* Feature/config ci by @BorgesNath1 in https://github.com/vilmar-classes-tads/LGPDTeam/pull/20
* Issue 1 by @BorgesNath1 in https://github.com/vilmar-classes-tads/LGPDTeam/pull/21
