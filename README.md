# Coursewise (public version for software testing portfolio)

[![CI](https://github.com/scroobrz/coursewise-public/actions/workflows/ci.yml/badge.svg)](https://github.com/scroobrz/coursewise-public/actions/workflows/ci.yml)

### Version

[![Java 21](https://img.shields.io/badge/Java-21-orange)](https://adoptium.net/)
[![Spring Boot 4.0.6](https://img.shields.io/badge/Spring%20Boot-4.0.6-6db33f)](https://spring.io/projects/spring-boot)

### Test Coverage

[![Coverage](https://scroobrz.github.io/coursewise-public/coverage-badge.svg)](https://scroobrz.github.io/coursewise-public/coverage/)
[![Method coverage](https://scroobrz.github.io/coursewise-public/method-coverage-badge.svg)](https://scroobrz.github.io/coursewise-public/coverage/)
[![Branch coverage](https://scroobrz.github.io/coursewise-public/branch-coverage-badge.svg)](https://scroobrz.github.io/coursewise-public/coverage/)

### Mutation Testing

[![Test strength](https://scroobrz.github.io/coursewise-public/test-strength-badge.svg)](https://scroobrz.github.io/coursewise-public/mutation/)
[![Mutation score](https://scroobrz.github.io/coursewise-public/mutation-badge.svg)](https://scroobrz.github.io/coursewise-public/mutation/)

## Live Test Results Site

This project has a live GitHub Pages deplyoment to showcase testing and test evaluation results. The [site](https://scroobrz.github.io/coursewise-public) consists of three pages:

- [Surefire Test Results Report](https://scroobrz.github.io/coursewise-public/tests/)
- [JaCoCo Coverage Report](https://scroobrz.github.io/coursewise-public/coverage/)
- [PIT Mutation Report](https://scroobrz.github.io/coursewise-public/mutation/)

All three provide detailed breakdowns of their relevant results.

The CI pipeline rebuilds and redeploys the site on each successful push to `main`, so the reports reflect the most recent successful build. Click any coverage or mutation badge above to go straight to the corresponding report.

## Portfolio Documents

Please find all supporting documents for my portfolio (each referred to by name within my portfolio) in `docs/`.

- `docs/Requirements-analysis-and-testing-strategies.pdf` contains my work for **LO1**: the full requirements specification and a breakdown of proposed testing strategies.
- `docs/Test-planning-document.pdf` contains my work for **LO2**: my full test plan (linking the planned testing to a V-model of software development) and an evaluation of that plan.
- `docs/Final-results.pdf` supports my work for both **LO3** and **LO4**: an overview of my final test suite and how it ended up compared to my test plan, a breakdown of evaluation criteria for the quality of my final test suite, a description of the final results of testing including the application of my evaluation criteria, and an analysis of the limitations of my test suite and how these limitations could be addressed.
- `docs/Code-review.pdf` contains a description of my work for **5.1**: a description of my approach to code review and the motivation behind that approach, the issues that surfaced as a result of conducting my code review, and my plans for integrating code reviews into this project going forward.
- `docs/Continuous-integration.pdf` supports my work for **LO5** *(5.2-5.4)*: a description of my GitHub Actions CI pipeline, including its triggers, build/test/verification and mutation-testing jobs, coverage gate, report artefacts, and GitHub Pages deployment, along with a discussion of its visibility and remaining limitations.

My portoflio itself is also included at `docs/Software-testing-portfolio.pdf`.

## About

This is a public repo derived from a private version of the same project containing proprietary code. Coursewise is a product I am building for my IEL entrepreneurship course, and the main private repo consists of a full-stack web application.

To keep the proprietary code private, this repo was created as a copy of just some core backend code, containing mostly authentication logic (registration, email verification, password login, magic-link two-factor and trusted devices).

For my software testing portfolio, I have thoroughly tested that existing auth system, developed functionality to support course reviews, and thoroughly testied that code too.