# Platforms

| Platform | A project is | Discovery | Versions | Files offered | Dependencies |
|---|---|---|---|---|---|
| GitHub | `owner/repo` | Repositories tagged `minecraft-plugin` | Releases; a version is a tag | Every release asset | `plugin.yml` or `paper-plugin.yml` in the repository at that tag, then the release jar, then the README |
| GitLab | Numeric id or `group/project` | Global project search (needs a token) or the public listing | Releases; a version is a tag | Every release link, fetched through `/releases/{tag}/downloads/{path}` | As GitHub |
| Modrinth | Slug or id, such as `luckperms` | Projects of type `plugin` | Versions for Bukkit, Spigot, Paper, Purpur and Folia; newest first. The latest is the newest of type `release`, never a beta or alpha | Every file of the version, primary first | The version's own dependency list, with project names |
| Hangar | `author/slug` | Project search | Paper versions; newest first | The Paper file, fetched from `/versions/{version}/PAPER/download` | The version's Paper plugin dependencies |
| SpigotMC | Numeric resource id | An author's resources, by numeric author id | The current version only | One jar, `{Title}-{version}.jar`, fetched from the download page | The `plugin.yml` inside the downloaded jar |

## Which file is downloaded

A provider never guesses. A download names the file it wants, exactly as the version
lists it (a name differing only in case also matches), and a name the version does not
list, or a file that is not a `.jar`, is refused with the list of files it has.

* The AI tools let the agent choose: the check-version tool lists every file, and the
  download tool requires one of those names as `target_file`.
* `/package install` and `/package update` have no agent, so they take the version's
  first `.jar` (on Modrinth the primary file) and name it themselves.

## How a jar is checked

A jar is only downloaded over `https`, and at most 256 MB. Its size and checksum are
compared with what the platform lists, and a file that differs is never written.

| Platform | Checksum |
|---|---|
| Modrinth | SHA-512 |
| Hangar | SHA-256 |
| GitHub | SHA-256, for assets GitHub keeps a digest of |
| GitLab, SpigotMC | None |

Without a checksum the report says `NOT VERIFIED` and shows the SHA-256 of the jar, so you
can compare it with what the author publishes.

## Limits worth knowing

* **SpigotMC** has no download API. MCPackage asks the download page for the jar and never
  follows a link inside a web page. A resource hosted elsewhere, or a page behind a browser check, fails with
  a message naming the page, so the jar can be fetched by hand.
* **SpigotMC** reports only a resource's current version, so a named older version
  cannot be installed from it.
* **Hangar** downloads use the Paper build of a version.
* **Modrinth** offers only stable builds. `/package install`, `/package update`, update
  checks and the AI check-version tool take the newest version of type `release`; a
  project with only beta or alpha versions is refused with the newest one named, and is
  installed only when that version is asked for by name.
* **Rate limits.** Anonymous GitHub calls are limited to 60 an hour. A rate-limited call
  says so and when to retry; add a token to raise the limit.
* **Versions.** An update is offered when the platform's newest version is a higher
  version number than the recorded one. Between two tags that do not start with a number,
  any other tag counts as newer.
