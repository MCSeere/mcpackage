package io.github.mcseere.mcpackage.common.service;

import io.github.mcseere.mcpackage.api.model.DownloadResult;

/**
 * Tells people whether a download could be checked.
 */
final class DownloadCheck {

    /**
     * Prevents instantiation: this class is a holder of a static text.
     */
    private DownloadCheck() {
    }

    /**
     * Describes the check of a download, to append to a sentence.
     *
     * @param download The download.
     * @return The text, starting with a comma.
     */
    static String describe(DownloadResult download) {
        return download.verified() ? ", checksum verified"
                : ", NOT VERIFIED because " + download.platform().displayName() + " lists no checksum for it (SHA-256 "
                        + download.sha256() + ")";
    }
}
