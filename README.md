# AISafe

Sistema de gestão e simulação de tráfego aéreo. Permite gerir companhias, frotas, rotas e planos de voo, validar planos escritos numa linguagem própria e simular voos em paralelo para detetar violações de segurança.

Projeto integrador do 4.º semestre da Licenciatura em Engenharia Informática do ISEP (2025/26), desenvolvido por uma equipa de 5 estudantes.

## Componentes

| Pasta | O que faz | Tecnologias |
|---|---|---|
| `aisafe-flight-control` | Aplicação principal: domínio, persistência, consolas e servidor TCP | Java 21, Maven, JPA, H2, JUnit |
| `lprog` | Linguagem dos planos de voo: gramática, validação e teste físico | ANTLR4, Java, C |
| `scomp` | Simulador de voos concorrente, com deteção de violações e relatórios | C, POSIX |
| `aisafe-logging-server` | Registo de acessos remotos, com páginas de consulta | Java, UDP, HTTP, AJAX |
| `docs` | Análise, desenho e testes de cada user story | Markdown, PlantUML |

## A minha contribuição

- **Rotas e planos de voo (Java):** criação de rotas e validação de planos de voo, com testes unitários.
- **Linguagem dos planos de voo (ANTLR4):** gramática, validador e mensagens de erro com linha e coluna.
- **Simulador (C):** base com processos, pipes e sinais e, mais tarde, memória partilhada POSIX.
- **Consulta de registos (HTTP):** servidor e páginas que se atualizam sozinhas por AJAX.

As restantes funcionalidades foram desenvolvidas pelos outros elementos da equipa.

## Como executar

Requisitos: JDK 21, Maven, GCC e Make. O simulador precisa de Linux ou WSL.

**Aplicação principal**

```bash
make -C lprog/src/main/c/flight_tester
mvn install
cd aisafe-flight-control
mvn install
mvn exec:java -pl aisafe.app.backoffice.console
```

**Simulador**

```bash
cd scomp
make
./air_sim config/opo_mad.cfg
```

**Servidor de registos**

```bash
cd aisafe-logging-server
mvn compile exec:java
```

Depois, abre `http://localhost:8080`.

## Notas

Esta é uma cópia para portefólio, sem os materiais da unidade curricular nem os scripts de instalação no servidor da escola. As passwords que aparecem no código são dados de teste.
