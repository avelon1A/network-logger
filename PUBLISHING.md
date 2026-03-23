# Publishing to Maven

This guide explains how to publish the `network-logger` KMP library to Maven Central (via Sonatype) or JitPack.

## 1. Using JitPack (Easiest)

JitPack is the fastest way to publish. It builds your GitHub repository on demand.

### Setup
1. Add the `maven-publish` plugin to `network-logger/build.gradle.kts`:
   ```kotlin
   plugins {
       // ... existing plugins
       id("maven-publish")
   }
   ```
2. Push your code to a public GitHub repository.
3. Go to [JitPack.io](https://jitpack.io) and enter your repo URL.
4. Click **Get it**.

---

## 2. Using Maven Central (Professional)

Publishing to Maven Central requires a Sonatype account and GPG signing.

### Step 1: Add Publishing Configuration
Add this block to your `network-logger/build.gradle.kts`:

```kotlin
publishing {
    publications {
        all {
            if (this is MavenPublication) {
                groupId = "com.github.amanToppo"
                artifactId = "network-logger"
                version = "1.0.0"

                pom {
                    name.set("Network Logger KMP")
                    description.set("Premium Network Monitoring for KMP")
                    url.set("https://github.com/yourusername/YourRepo")
                    licenses {
                        license {
                            name.set("The Apache License, Version 2.0")
                            url.set("http://www.apache.org/licenses/LICENSE-2.0.txt")
                        }
                    }
                    developers {
                        developer {
                            id.set("yourid")
                            name.set("Your Name")
                        }
                    }
                    scm {
                        connection.set("scm:git:git://github.com/yourusername/YourRepo.git")
                        developerConnection.set("scm:git:ssh://github.com/yourusername/YourRepo.git")
                        url.set("https://github.com/yourusername/YourRepo")
                    }
                }
            }
        }
    }
}
```

### Step 2: Configure Credentials
Add your Sonatype credentials to `~/.gradle/gradle.properties`:

```properties
ossrhUsername=your_username
ossrhPassword=your_password
signing.keyId=your_key_id
signing.password=your_key_password
signing.secretKeyRingFile=/path/to/secring.gpg
```

### Step 3: Run Publish Task
Run the follow command in your terminal:
```bash
./gradlew :network-logger:publish
```

---

## 🛠 Recommended Workflow
For initial releases and internal testing, **JitPack** is highly recommended. For official SDK distribution to the public, **Maven Central** is the industry standard.
