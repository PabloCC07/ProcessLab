# ProcessLab

ProcessLab is a Windows desktop application that launches and monitors Java child processes. It lets you configure a task, inspect its exit status, and compare sequential and parallel runs from a JavaFX interface.

Built as a second-year **DAM (Multiplatform Application Development)** team project. The application interface is in Spanish.

> **Version covered by this README:** The features and demo below refer to the current implementation on [`codex/portfolio-readiness`](https://github.com/PabloCC07/ProcessLab/tree/codex/portfolio-readiness), under review in [pull request #1](https://github.com/PabloCC07/ProcessLab/pull/1). Use the branch-specific clone command below to run it.

## Features

| Feature | What you can do |
| --- | --- |
| **TextAnalyzer** | Analyze text typed into the form or loaded from a file. View text statistics and count occurrences of a word. |
| **PrimeBenchmark** | Count primes up to a chosen limit. Run one instance, run several in sequence, or start all requested instances in a single monitor cycle. Each instance processes the same range. |
| **Pipeline** | Connect PrimeBenchmark's standard output to TextAnalyzer's standard input and analyze the resulting summary. |
| **Process monitor** | Inspect the PID, state, elapsed time, and exit code of each child. Request cancellation and view the total time for a group of runs. |
| **Input and output** | Send UTF-8 text or choose a file as input. Capture, redirect to a file, or discard standard output and standard error independently. Captured output becomes available when the process exits. |

## Run locally

**Requirements:** Windows, JDK 24, Git, and an internet connection for the first Maven run. Set `JAVA_HOME` to your JDK 24 installation and add its `bin` directory to `PATH`. The included Maven Wrapper downloads the configured Maven version, so a separate Maven installation is optional.

Open PowerShell and run:

```powershell
git clone --branch codex/portfolio-readiness https://github.com/PabloCC07/ProcessLab.git
cd ProcessLab
java -version
.\mvnw.cmd clean verify
.\mvnw.cmd javafx:run
```

If GitHub prompts for credentials while the repository is private, sign in with an account that has access. Close the application window to end the Maven run.

### Quick demo

1. Select **TextAnalyzer**. Choose **Texto**, enter `Java runs. Java works.` and search for `Java`. Keep both output channels on **Capturar**.
2. Click **Ejecutar proceso** and select the finished row. The `stdout` panel should show `Apariciones: 2` and the monitor should report exit code `0`.
3. Select **PrimeBenchmark**, set the limit to `10000`, and run six instances in **Secuencial** and then **Paralelo**. Compare the total times in **Resultados de las pruebas**.

## Screenshots

Screenshots of the current application will be added after a fresh run. The quick demo above shows how to reproduce the views.

## Architecture

ProcessLab follows a model–view–controller structure. The controller reads the form and updates the interface. The model prepares commands, manages child processes, and stores their results. The workload programs have separate entry points.

```text
src/main/
├── java/org/example/processlab/
│   ├── control/      JavaFX controller and UI updates
│   ├── modelo/       Run settings, process management, streams, and results
│   └── programas/    TextAnalyzer and PrimeBenchmark entry points
└── resources/org/example/processlab/
    ├── principal-view.fxml
    └── estilos.css
```

### Technologies and technical concepts

| Area | Implementation |
| --- | --- |
| **Java 24 and JavaFX 21.0.6** | Modular Java application with a JavaFX controller, an FXML view, and CSS styling. |
| **Maven Wrapper** | Reproducible Maven version and dependency setup for compiling and running the application. |
| **Process lifecycle** | `ProcessBuilder` creates child processes. The monitor polls `isAlive()` and retrieves the exit code with `waitFor()` after the child has exited. |
| **Process I/O** | `ComunicacionProcesos` sends UTF-8 input in blocks and handles captured output. The pipeline uses `ProcessBuilder.startPipeline()`. |
| **Validation and error handling** | `PreparadorComandos` checks arguments and file destinations. Execution records distinguish launch failures, communication failures, and cancellation. |

## Project status

The core academic features are implemented. The current version targets Windows because it launches child processes through `java.exe`. The project is run from source with Maven and has no committed automated test suite.

Possible improvements include automated tests for process execution and redirection, cross-platform child process launch, and measuring UI responsiveness when starting large parallel groups.

## Credits

Developed as a team project for DAM. Portfolio contact: **Pablo Cuadrado** ([@PabloCC07](https://github.com/PabloCC07)).
