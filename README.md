# Maths Tutor

A Java web app that helps Class 10 students find the first mistake in their maths working. A student can upload a notebook photo, check that their handwriting was read correctly, and ask for a hint. They can then type a correction or explain what they still find confusing.

**Demo video** — [Open the Maths Tutor demo folder](https://drive.google.com/drive/folders/1CbcRPSumpzuTlvorbNlV3PvhPBH0YlCP?usp=sharing)

## Run locally on Windows

You’ll need **JDK 21** and **Ollama**. The project includes the Maven wrapper.

1. Clone the repository and open the project folder.

   ```powershell
   git clone https://github.com/palak12-30/math-tutor.git
   cd math-tutor
   ```

2. Open Ollama and download the vision model. Use the exact tag below. The app is configured for the instruction-tuned version.

   ```powershell
   ollama pull qwen3-vl:2b-instruct
   ```

3. Start Spring Boot. Leave Ollama running so the app can reach it on port `11434`.

   ```powershell
   .\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081"
   ```

4. Open **http://localhost:8081**. Choose **Create account** or sign in with a demo account.

   | Username | Password |
   | --- | --- |
   | `student-a` | `DemoMath-A` |
   | `student-b` | `DemoMath-B` |

The first run downloads the model and Maven dependencies. The tutor runs locally and requires no AI API key.

## Try the tutor

Write these two lines on paper and take a photo. Leave the mistake in the second line.

```text
3(x + 2) = 15
3x + 2 = 15
```

1. Choose the JPG or PNG photo and click **Read photo**.
2. Check that the question box contains `3(x + 2) = 15` and that line 2 in the working box still says `3x + 2 = 15`. Both boxes are editable.
3. Click **Ask the tutor**. For this example, the tutor flags line 2 and asks which terms the multiplier applies to.
4. Try either student response:
   - **A student who understands** can correct line 2 to `3x + 6 = 15` and ask the tutor to check their working again.
   - **A student who is still confused** can type “I know why the 3 multiplies x. Why does it multiply the 2 as well?” in **Your reply** and continue the conversation.

For a theory question, type directly in the question box and leave the working blank.

## How it works

- **Reading the notebook.** Spring Boot sends the photo to Qwen through Ollama. The transcription prompt asks the model to preserve the student’s original steps, including mistakes. The student can correct a misread sign or bracket before asking for feedback.
- **Checking an equation.** For supported one-variable linear equations, `EquationChecker` uses exact integer arithmetic to compare the solution sets of consecutive lines. This accepts different valid methods. For example, both `3x + 6 = 15` and `x + 2 = 5` are valid next steps from `3(x + 2) = 15`.
- **Giving a hint.** When the checker finds a change in the solution set, the tutor identifies the line and asks a guiding question. Theory questions, unsupported expressions, and conversational follow-ups use the local model.
- **Continuing the conversation.** The browser sends the original question, the student’s working, and the previous turns with each follow-up. This lets a student ask about a particular hint or propose a correction in their own words.
- **Student accounts.** Spring Security protects the tutor endpoints with JWTs. Registered usernames and BCrypt password hashes are stored in a local H2 database. The browser keeps the token and conversation in memory.

## Run the tests

From the project folder:

```powershell
.\mvnw.cmd test
```

The equation-checker tests cover a missed distribution, two valid ways to transform an equation, fractional solutions, equations with all or no solutions, and unsupported nonlinear input.

## Known limitations

- Handwriting recognition can misread brackets, signs, or line breaks. The app initially uses the first transcribed line as the question, so a question spread across several lines may need editing.
- The exact checker covers a subset of one-variable linear equations. Geometry proofs, other topics, and free-text follow-ups rely on the model and can contain mistakes.
- Response time depends on the computer running Ollama. Refreshing the page clears the conversation and requires signing in again.

## Tools and credits

Built with Java 21, Spring Boot, Spring Security, Maven, H2, HTML, CSS, and JavaScript. The vision and language model is **Qwen3-VL 2B Instruct**, served by Ollama. ChatGPT/Codex assisted with implementation and debugging.

- [Spring Boot](https://spring.io/projects/spring-boot)
- [Spring Security](https://spring.io/projects/spring-security)
- [H2 Database](https://www.h2database.com/)
- [Ollama](https://ollama.com/)
- [Qwen3-VL 2B Instruct model](https://ollama.com/library/qwen3-vl:2b-instruct)
