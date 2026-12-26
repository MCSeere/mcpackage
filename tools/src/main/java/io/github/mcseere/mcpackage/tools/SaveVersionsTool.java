package io.github.mcseere.mcpackage.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.agent.ToolArguments;
import io.github.mcseere.mcpackage.api.Permissions;
import io.github.mcseere.mcpackage.api.ProviderException;
import io.github.mcseere.mcpackage.api.ProviderException.Reason;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.model.PluginNote;
import io.github.mcseere.mcpackage.common.MCPackageProvider;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Saves the plugin versions a person names, so {@code /package update} knows what this server runs. */
final class SaveVersionsTool implements AgentTool {

    private final MCPackageProvider packages;
    private final PackageToolPort port;

    SaveVersionsTool(MCPackageProvider packages, PackageToolPort port) {
        this.packages = packages;
        this.port = port;
    }

    @Override
    public String getName() {
        return "mcpackage_save_versions";
    }

    @Override
    public List<String> getCategories() {
        return List.of(PackageTools.CATEGORY_ID);
    }

    @Override
    public String getPermission() {
        return Permissions.UPDATE;
    }

    @Override
    public String getDescription() {
        return "Saves which version of each plugin this server runs now, one text file per plugin, so /package update can "
                + "compare it with the newest version. Call it when a person names plugin versions, with all of them at once. "
                + "Use only versions the person named.";
    }

    @Override
    public String getParametersJsonSchema() {
        return "{\"type\": \"object\", \"properties\": {\"plugins\": {\"type\": \"array\", \"items\": {\"type\": \"object\", "
                + "\"properties\": {\"name\": {\"type\": \"string\", \"description\": \"The plugin name.\"}, "
                + "\"version\": {\"type\": \"string\", \"description\": \"The version on this server.\"}, "
                + "\"platform\": {\"type\": \"string\", \"enum\": [\"github\", \"gitlab\", \"modrinth\", \"hangar\", \"spigotmc\"], "
                + "\"description\": \"Where it comes from. Leave it out when it is not known.\"}, "
                + "\"project\": {\"type\": \"string\", \"description\": \"Its project there, such as owner/repo on GitHub.\"}}, "
                + "\"required\": [\"name\", \"version\"]}}}, \"required\": [\"plugins\"]}";
    }

    @Override
    public CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller) {
        return ToolAccess.run(this.port, caller, getPermission(), () -> this.packages.saveVersions(notes(arguments))
                .thenApply(SaveVersionsTool::answer));
    }

    private static List<PluginNote> notes(Map<String, Object> arguments) {
        List<PluginNote> notes = new ArrayList<>();
        if (arguments.get("plugins") instanceof List<?> plugins) {
            for (Object plugin : plugins) {
                if (plugin instanceof Map<?, ?> values) {
                    Map<String, Object> fields = new HashMap<>();
                    values.forEach((key, value) -> fields.put(String.valueOf(key), value));
                    notes.add(PluginNote.of(ToolArguments.text(fields, "name"), ToolArguments.text(fields, "version"),
                            PlatformType.fromId(ToolArguments.text(fields, "platform")).orElse(null),
                            ToolArguments.text(fields, "project")));
                }
            }
        }
        if (notes.isEmpty()) {
            throw new ProviderException(Reason.INVALID_INPUT, "The 'plugins' argument must list at least one plugin.");
        }
        return notes;
    }

    private static String answer(List<PluginNote> saved) {
        List<String> noSource = saved.stream().filter(note -> !note.hasSource()).map(PluginNote::name).toList();
        List<String> noJar = saved.stream().filter(note -> note.jar().isEmpty()).map(PluginNote::name).toList();
        return "Saved the versions of " + saved.size() + " plugin(s)."
                + (noSource.isEmpty() ? "" : " Not known where these come from: " + String.join(", ", noSource)
                + ". Find each with a discovery tool or ask the person, then call this again with its platform and project;"
                + " until then /package update skips it.")
                + (noJar.isEmpty() ? "" : " No jar in the plugins folder holds these: " + String.join(", ", noJar) + ".");
    }
}
