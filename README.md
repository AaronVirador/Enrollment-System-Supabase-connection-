# Enrollment System: Beginner Guide

A Java web app. It runs on your computer (localhost) and keeps its data in Supabase. You open it in a browser at http://localhost:8080.

## Folder map

| Folder or file | What is inside | Edit it when you want to... |
|---|---|---|
| `assets/` | Images and styles | Replace the logo or background, or change colors |
| `assets/login.css` | Login page styles | Change the login colors (the `:root` box at the top) |
| `assets/app.css` | Dashboard styles | Change the header or button colors |
| `sql/supabase/` | Database setup scripts for Supabase | Change the table design (see "Setting up Supabase") |
| `src/app/Main.java` | Starts the server and lists every page address | Add a new page |
| `src/config/AppConfig.java` | Reads the settings from environment variables (no passwords in the code) | Add a new setting |
| `src/db/Database.java` | Opens the Supabase connection and sets the role for each request | Rarely |
| `src/db/DbCheck.java` | Connection check you run once during setup | Rarely |
| `src/model/` | `Role.java` (the roles) and `User.java` | Add or rename a role |
| `src/util/` | `PasswordUtil.java` (password hashing) and text helpers | Rarely |
| `src/dao/` | Database queries (`UserDao.java`) | Add a new database query |
| `src/ui/` | What each screen looks like | Change text and layout of a screen |
| `src/web/` | Login checks, access rules, page routing. `LoginLimiter.java` holds the 3-try, 30-second sign-in pause | Change who can open which page, or the sign-in pause |
| `src/model/EastianHelp.java` | Eastian's explanations and examples for each question | Change what Eastian says about a question |
| `setup.ps1` / `setup.sh` | Start scripts: check Java, compile, start the server | Rarely |
| `lib/` | Extra Java files the app needs (the Postgres driver goes here) | Add the driver jar |

## The pages (in `src/ui/`)

| File | Screen |
|---|---|
| `LoginPage.java` | Welcome screen with the role buttons, and the sign-in form |
| `EnrolleePage.java` | Enrollee page (no login needed) |
| `AdminPage.java` | Admin dashboard |
| `AdviserPage.java` | Adviser dashboard |
| `RegistrarPage.java` | Registrar dashboard |
| `Layout.java` | The shared frame around every page (header, panels) |

## Easy changes

**Change the text on a page:** open its file in `src/ui/` and edit the text inside the `String body = """ ... """;` block. Keep the tags such as `<h1>` and `<p>`.

**Change the colors on the login page:** open `assets/login.css` and edit the `:root` box at the top:
```css
:root {
  --green: #1f8a46;          /* buttons and accents */
  --navy-rgb: 1, 23, 61;     /* the tint over the photo */
  --overlay-opacity: .65;    /* 0 = no tint, 1 = solid */
}
```

**Change the database password:** do not put it in a file. Change it in the Supabase SQL editor, then update the `DB_PASSWORD` environment variable (see "Connect the app to Supabase").

**Add a picture:** put the file in `assets/`. In HTML, use it as `<img src="/assets/yourfile.png">`.

## What to download

| What | Needed for | Where to get it |
|---|---|---|
| JDK 21 or newer (Java) | Running the system | Windows: https://adoptium.net (choose Temurin, JDK 21 or newer, MSI installer). Linux: `sudo apt install openjdk-21-jdk` |
| This project | Everything | The GitHub repository, or the zip file |
| Git (optional) | Downloading and updating from GitHub | Windows: https://git-scm.com. Linux: `sudo apt install git` |
| PostgreSQL JDBC driver `postgresql-42.7.4.jar` | Connecting to Supabase | https://jdbc.postgresql.org/download/ (choose version 42.7.4, the plain `.jar`). Copy it into the `lib` folder |
| A Supabase account and project | Storing the data | https://supabase.com (free plan is enough) |

Check Java after installing: `javac -version` should print `javac 21` or higher. On Windows, close and reopen PowerShell first.

## Setting up Supabase (one time)

Do these steps once, in order. Keep every password private: do not paste it into chat, into a file, or into GitHub.

**Step 1. Create the project.** Sign in at https://supabase.com, click **New project**, and choose a name, a region close to you, and a strong database password. Save that password in a password manager.

**Step 2. Create the tables.** In the dashboard, open **SQL Editor**, click **New query**, paste the whole contents of `sql/supabase/002_database.sql`, and click **Run**. It should finish with "Success". The tables are in the schemas `accounts`, `security`, `enrollment`, `documents` and `audit`. To see them, open **Table Editor** and change the schema dropdown from `public` to one of those names.

Then run the same way: `sql/supabase/003_upcoming_students.sql`, then `sql/supabase/004_roster_name_match.sql`, then `sql/supabase/005_school_years.sql`, then `sql/supabase/006_results.sql`. These create the student roster, the school years and the one-enrollment-per-year rule.

**Step 3. Set the server's database password.** This is the login the app uses. In the SQL Editor, run this, replacing the placeholder with a new strong password (generate it with a password manager; do not reuse an old one):
```sql
alter role app_server with password '<your new password>';
```

**Step 4. Get the connection address.** Click **Connect** at the top of the dashboard, then choose **Session pooler**. Copy the address shown. It looks like `aws-0-<region>.pooler.supabase.com`, and its user name looks like `postgres.<project-id>`. You will change that user name in Step 6.

**Step 5. Put the driver in place.** Copy `postgresql-42.7.4.jar` into the project's `lib` folder (see "What to download").

**Step 6. Set the environment variables on your computer.** These hold the settings and the password, so they never go into the project files.

- `DB_URL` = `jdbc:postgresql://<pooler address from Step 4>:5432/postgres?sslmode=require`
- `DB_USER` = `app_server.<your project id>` (the project id is the part of the Step 4 user name after the dot)
- `DB_PASSWORD` = the password you set in Step 3

On **Windows** (PowerShell), run each line once, replacing the values in `< >`, then close and reopen PowerShell:
```powershell
setx DB_URL "jdbc:postgresql://<pooler address>:5432/postgres?sslmode=require"
setx DB_USER "app_server.<project id>"
setx DB_PASSWORD "<your password>"
```

On **Linux or macOS**, add these lines to the end of `~/.bashrc` (or `~/.zshrc` on macOS), replacing the values in `< >`, then open a new terminal:
```bash
export DB_URL="jdbc:postgresql://<pooler address>:5432/postgres?sslmode=require"
export DB_USER="app_server.<project id>"
export DB_PASSWORD="<your password>"
```

**Step 7. Check the connection.** From the project folder, compile and run the check:

Windows (PowerShell):
```powershell
javac -encoding UTF-8 -d out -cp "lib/*" (Get-ChildItem -Recurse -Filter *.java src | ForEach-Object { $_.FullName })
java -cp "out;lib/*" db.DbCheck
```

Linux or macOS:
```bash
javac -encoding UTF-8 -d out -cp "lib/*" $(find src -name "*.java")
java -cp "out:lib/*" db.DbCheck
```

You should see `OK` for both checks. If you see an error:
- `Set DB_URL and DB_PASSWORD` means Step 6 did not take effect. Close and reopen the terminal.
- `password authentication failed` means the password in `DB_PASSWORD` does not match Step 3.
- `ClassNotFoundException: org.postgresql.Driver` means the jar is not in `lib`.
- Anything else: copy the first line of the error and ask for help. Never copy the password into the message.

## Quick start on Windows (PowerShell)

1. Open the project folder in File Explorer, click the address bar, type `powershell`, and press Enter.
2. Run:
   ```powershell
   powershell -ExecutionPolicy Bypass -File .\setup.ps1
   ```
   The script checks Java, compiles the project, and starts the server.
3. Open http://localhost:8080 in your browser.
4. To stop, click the PowerShell window and press **Ctrl + C**.

If Windows Firewall asks about Java, allow it on private networks.

## Quick start on Linux (and macOS)

```bash
cd enrollment-system
chmod +x setup.sh     # only needed once
./setup.sh
```

Then open http://localhost:8080. To stop, press **Ctrl + C**.

## Updating the project

- **From GitHub:** `git pull` in the project folder, then run the setup script again.
- **From a new zip:** unzip it over the old folder (keep the `lib` folder with the driver jar), then run the setup script again.

## Doing it by hand (if the script does not work)

Windows (PowerShell):
```powershell
javac -encoding UTF-8 -d out -cp "lib/*" (Get-ChildItem -Recurse -Filter *.java src | ForEach-Object { $_.FullName })
java -cp "out;lib/*" app.Main
```

Linux or macOS:
```bash
javac -encoding UTF-8 -d out -cp "lib/*" $(find src -name "*.java")
java -cp "out:lib/*" app.Main
```

**Always run these from the project folder.** The app finds the `assets` folder relative to where you start it.

## Creating the first admin account (one time)

The app has no demo accounts. The first admin is made by hand, so its password is never stored in the project.

1. Make the password hash. Run this from the project folder and type the new password twice (it is hidden while you type):
   ```bash
   java -cp "out:lib/*" db.MakeHash
   ```
   On Windows, use `java -cp "out;lib/*" db.MakeHash`. It prints one long line starting with `pbkdf2_sha256$`.
2. Open the Supabase **SQL Editor**, paste this, replace `<hash>` with the printed line, and click **Run**:
   ```sql
   insert into accounts.users (username, full_name, role, password_hash)
   values ('admin', 'School Administrator', 'ADMIN', '<hash>');
   ```
3. Start the app and sign in as `admin` with the password you typed.

## Creating the adviser and registrar accounts

Do this the same way as the admin, once for each account:

1. Make a hash for the account's password with `db.MakeHash` (see above). Use a password of at least 10 characters.
2. In the Supabase **SQL Editor**, run one insert per account, replacing the hashes:
   ```sql
   insert into accounts.users (username, full_name, role, password_hash) values
     ('adviser', 'Ms. Santos', 'ADVISER', '<adviser hash>'),
     ('registrar', 'Mr. Reyes', 'REGISTRAR', '<registrar hash>');
   ```
   The role must be exactly `ADVISER` or `REGISTRAR`. Each username must be unique.
3. Sign in as `admin`, open the **Advisers** page, and assign each adviser to a section. An adviser sees no students until this is done.

Passwords are never stored in the project files. Keep them in a password manager.
