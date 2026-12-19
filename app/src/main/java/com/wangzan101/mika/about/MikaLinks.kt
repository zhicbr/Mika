package com.wangzan101.mika.about

/** 更新检查与下载的发布地址。 */
object MikaLinks {
    const val REPO = "https://github.com/zhicbr/Mika"
    const val RELEASES = "$REPO/releases"
    /** 检查更新只问本仓库 GitHub 发布页(不登录,每小时有次数限制)。 */
    const val LATEST_RELEASE_API = "https://api.github.com/repos/zhicbr/Mika/releases/latest"
    /** 离线语音包仍沿用上游已发布的资源附件（仅在用户手动下载语音包时放行）。 */
    const val VOICE_PACK_RELEASE = "https://github.com/wangzan101/Mika/releases/download/voice-models-v1/"
}
