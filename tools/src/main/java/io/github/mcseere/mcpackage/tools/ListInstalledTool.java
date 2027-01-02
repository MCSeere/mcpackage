package io.github.mcseere.mcpackage.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcseere.mcpackage.api.Permissions;
import io.github.mcseere.mcpackage.common.MCPackageProvider;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/** Lists the plugins MCPackage recorded on this server, with platform, project, version and file. */
final class ListInstalledTool implements AgentTool {

    private final MCPackageProvider packages;
    private final PackageToolPort port;

    ListInstalledTool(MCPackageProvider packages, PackageToolPort port) {
        this.packages = packages;
        this.port = port;
    }

    @Override
    public String getName() {
        return "mcpackage_list_installed";
    }

    @Override
    public List<String> getCategories() {
        return List.of(PackageTools.CATEGORY_ID);
    }

    @Override
    public String getPermission() {
        return Permissions.LIST;
    }

    @Override
    public String getDescription() {
        return "Lists the plugins MCPackage recorded on this server, with platform, project, version and file. Read-only.";
    }

    @Override
    public String getParametersJsonSchema() {
        return "{\"type\": \"object\", \"properties\": {}}";
    }

    @Override
    public CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller) {
        return ToolAccess.run(this.port, caller, getPermission(), () -> this.packages.installedPackages()
                .thenApply(installed -> installed.isEmpty() ? "MCPackage has recorded no plugin." : installed.stream()
                        .map(one -> one.platform().id() + " " + one.projectId() + " " + one.version() + " (" + one.fileName() + ")")
                        .collect(Collectors.joining("\n"))));
    }
}
