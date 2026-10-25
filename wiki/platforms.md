# Platforms

| Platform | A project is | Discovery | Versions | Download | Dependencies |
|---|---|---|---|---|---|
| GitHub | `owner/repo` | Repositories tagged `minecraft-plugin` | Releases; a version is a tag | The release's first `.jar` asset | `plugin.yml` or `paper-plugin.yml` in the repository at that tag, then the release jar, then the README |
| GitLab | Numeric id or `group/project` | Global project search (needs a token) or the public listing | Releases; a version is a tag | The first `.jar` release link, through `/releases/{tag}/downloads/{path}` | As GitHub |
| Modrinth | Slug or id, such as `luckperms` | Projects of type `plugin` | Versions for Bukkit, Spigot, Paper, Purpur and Folia; newest first | The version's primary file | The version's own dependency list, with project names |
| Hangar | `author/slug` | Project search | Paper versions; newest first | `/versions/{version}/PAPER/download` | The version's Paper plugin dependencies |
| SpigotMC | Numeric resource id | An author's resources, by numeric author id | The current version only | The resource's download page | The `plugin.yml` inside the downloaded jar |

## Limits worth knowing

* **SpigotMC** has no download API. MCPackage fetches the download page and follows one
  link to a jar. A resource hosted elsewhere, or a page behind a browser check, fails with
  a message naming the page, so the jar can be fetched by hand.
* **SpigotMC** reports only a resource's current version, so a named older version
  cannot be installed from it.
* **Hangar** downloads use the Paper build of a version.
* **Rate limits.** Anonymous GitHub calls are limited to 60 an hour. A rate-limited call
  says so and when to retry; add a token to raise the limit.
* **Versions.** An update is offered when the platform's newest version is a higher
  version number than the recorded one, or, where either is not a number, simply a
  different version.
