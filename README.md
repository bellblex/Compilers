# Compiler Project

For the last delivery (CP3), complete the following sections.

## Participation

| Name | Student Number | Contribution |
|---|---:|---:|
| Bernardo Neves | upXXXXXXX | 25% |
| Eduarda Magno | upXXXXXXX | 25% |
| Guilherme Sá | up202409670 | 25% |
| João Brás | upXXXXXXX | 25% |

## Self-Evaluation

Project grade: XX/20

| Name | Self-evaluation |
|---|---:|
| Bernardo Neves | XX/20 |
| Eduarda Magno | XX/20 |
| Guilherme Sá | 19/20 |
| João Brás | XX/20 |

## Implemented Extensions

| Extension | Stage implemented |
|---|---|
| Arbitrary position of fields and methods | Parser, Semantic Analysis, OLLIR generation, Jasmin generation |
| Method visibility | Parser, Semantic Analysis, OLLIR generation, Jasmin generation |
| Field initializers | Parser, Semantic Analysis, OLLIR generation, Jasmin generation |
| Additional arithmetic operations | Parser, Semantic Analysis, OLLIR generation, Jasmin generation |
| Additional logical operations | Parser, Semantic Analysis, OLLIR generation, Jasmin generation |
| Local static methods | Semantic Analysis, OLLIR generation, Jasmin generation |
| Implicit `this` calls | Parser, Semantic Analysis, OLLIR generation, Jasmin generation |
| Multidimensional arrays | Parser, Semantic Analysis, OLLIR generation, Jasmin generation |

## Declaration of AI Tools Used

AI tools/services used in this work:

The following tools were used:
  - LLM-based tools: used to support debugging, analyze failing tests and error messages, review code, identify mistakes, and discuss possible implementation approaches.

- All content has been reviewed, understood, validated, and we assume full responsibility for the work in this repository.

# Repository Structure

The base repository has several folders, the main ones are:

- `src`: The source folder for the project.
- `test`: Folder for our own tests.
- `test-public`: Public tests, similar to the majority of the private tests that will be used for evaluation. **Do not change the contents of this folder.**

The remaining folders are:

- `libs`: Libraries in JAR format, required for the project.
- `libs-jmm`: Java code that can be imported in Java-- classes. Contains a `java` folder with the source code, and a `compiled` folder with the same classes in compiled format. The build system automatically compiles the files inside the `java` folder and stores them in the `compiled` folder.