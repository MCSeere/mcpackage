package io.github.mcseere.mcpackage.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcseere.mcpackage.api.Permissions;
import io.github.mcseere.mcpackage.common.MCPackageProvider;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Checks every plugin MCPackage recorded for a newer version, like /package update check. */
final class CheckUpdatesTool implements AgentTool {

    private final MCPackageProvider packages;
    private final PackageToolPort port;

    CheckUpdatesTool(MCPackageProvider packages, PackageToolPort port) {
        this.packages = packages;
        this.port = port;
    }

    @Override
    public String getName() {
        return "mcpackage_check_updates";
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
        return "Checks every plugin MCPackage recorded for a newer version, like /package update check. It downloads nothing.";
    }

    @Override
    public String getParametersJsonSchema() {
        return "{\"type\": \"object\", \"properties\": {}}";
    }

    @Override
    public CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller) {
        return ToolAccess.run(this.port, caller, getPermission(), () -> this.packages.update(false).thenApply(ReportText::of));
    }
}
