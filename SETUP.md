# Setup - run these in order

```powershell
cd "C:\Users\Cyber Lab\Desktop\2023485_LabFinal\event-registration"

mvn clean compile
mvn test
java -cp target/classes com.eventreg.App
```

Screenshot: the `mvn test` summary, and the `App` output.

## Git and GitHub

```powershell
git init
git branch -M main
git add .
git commit -m "chore: event registration system skeleton with Maven and CI"
```

Create an empty repo on github.com named `event-registration`, no README, then:

```powershell
git remote add origin https://github.com/<your-username>/event-registration.git
git push -u origin main
```

The first push opens a browser sign-in window. Sign in there and it caches the
credential for the rest of the lab.

If no browser window appears, use a personal access token as the password:
GitHub > Settings > Developer settings > Personal access tokens > Tokens
(classic) > Generate new token > tick `repo`.

## CI

The workflow is already at `.github/workflows/maven-ci.yml`, so the pipeline
runs the moment you push. Check the **Actions** tab and screenshot the green run.

To show a failed pipeline as well, break something on purpose:

```java
int broken = "not a number";
```

Commit, push, screenshot the red run, then revert it.
