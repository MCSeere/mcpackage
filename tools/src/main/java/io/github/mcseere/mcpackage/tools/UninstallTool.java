package io.github.mcseere.mcpackage.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.agent.ToolArguments;
import io.github.mcseere.mcpackage.api.model.PlatformType;
import io.github.mcseere.mcpackage.api.Permissions;
import io.github.mcseere.mcpackage.common.MCPackageProvider;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Uninstalls a plugin MCPackage recorded, like /package uninstall: its record goes now and its jar when the server stops. */
final class UninstallTool implements AgentTool {

    private final MCPackageProvider packages;
    private final PackageToolPort port;

    UninstallTool(MCPackageProvider packages, PackageToolPort port) {
        this.packages = packages;
        this.port = port;
    }

    @Override
    public String getName() {
        return "mcpackage_uninstall";
    }

    @Override
    public List<String> getCategories() {
        return List.of(PackageTools.CATEGORY_ID);
    }

    @Override
    public String getPermission() {
        return Permissions.UNINSTALL;
    }

    @Override
    public boolean needsConfirmation() {
        return true;
    }

    @Override
    public String getDescription() {
        return "Uninstalls a plugin MCPackage recorded, like /package uninstall: its record goes now and its jar when the server stops.";
    }

    @Override
    public String getParametersJsonSchema() {
        return "{\"type\": \"object\", \"properties\": {\"platform\": {\"type\": \"string\", \"enum\": [\"github\", \"gitlab\", \"modrinth\", \"hangar\", \"spigotmc\"]}, \"project\": {\"type\": \"string\", \"description\": \"The project, as mcpackage_list_installed names it.\"}}, \"required\": [\"platform\", \"project\"]}";
    }

    @Override
    public CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller) {
        return ToolAccess.run(this.port, caller, getPermission(), () -> {
            PlatformType platform = PlatformType.fromId(ToolArguments.text(arguments, "platform")).orElse(null);
            String project = ToolArguments.text(arguments, "project");
            if (platform == null || project.isEmpty()) {
                return CompletableFuture.completedFuture("Error: The 'platform' and 'project' arguments are required.");
            }
            return this.packages.uninstall(platform, project).thenApply(ReportText::of);
        });
    }
}
