package com.mrx7014.aivo.tools

import com.mrx7014.aivo.domain.model.TermuxProposal

/**
 * Pure Termux RUN_COMMAND intent spec builder and high-risk command detector.
 * Aivo NEVER auto-executes commands: proposals always require an explicit tap per run.
 */
object TermuxCommandPolicy {
    const val TERMUX_PACKAGE = "com.termux"
    const val TERMUX_SERVICE_CLASS = "com.termux.app.RunCommandService"
    const val ACTION_RUN_COMMAND = "com.termux.RUN_COMMAND"
    const val PERMISSION_RUN_COMMAND = "com.termux.permission.RUN_COMMAND"

    const val EXTRA_COMMAND_PATH = "com.termux.RUN_COMMAND_PATH"
    const val EXTRA_ARGUMENTS = "com.termux.RUN_COMMAND_ARGUMENTS"
    const val EXTRA_WORKDIR = "com.termux.RUN_COMMAND_WORKDIR"
    const val EXTRA_BACKGROUND = "com.termux.RUN_COMMAND_BACKGROUND"
    const val EXTRA_PENDING_INTENT = "com.termux.RUN_COMMAND_PENDING_INTENT"

    const val EXTRA_RESULT_BUNDLE = "com.termux.execute.EXTRA_PLUGIN_RESULT_BUNDLE"
    const val EXTRA_STDOUT = "stdout"
    const val EXTRA_STDERR = "stderr"
    const val EXTRA_EXIT_CODE = "exitCode"
    const val EXTRA_ERR = "err"
    const val EXTRA_ERRMSG = "errmsg"

    const val TERMUX_BIN_PREFIX = "/data/data/com.termux/files/usr/bin/"
    const val TERMUX_BASH_PATH = "/data/data/com.termux/files/usr/bin/bash"

    private val HIGH_RISK_PATTERNS = listOf(
        Regex("""\brm\s+-[a-zA-Z]*[rf][a-zA-Z]*"""),
        Regex("""\bsudo\b"""),
        Regex("""\bsu\s"""),
        Regex("""\bdd\s+if="""),
        Regex("""\bmkfs(\.[a-z0-9]+)?\b"""),
        Regex("""\bchmod\s+(-R\s+)?777\b"""),
        Regex("""\b(curl|wget)\b[^|]*\|\s*(sh|bash|zsh|python|perl)\b"""),
        Regex("""\bbase64\b[^|]*\|\s*(sh|bash)\b"""),
        Regex("""\beval\s+"""),
        Regex("""\b(reboot|shutdown|poweroff)\b"""),
        Regex(""">\s*/dev/"""),
        Regex("""\b(kill\s+-9|killall|pkill)\b"""),
        Regex(""">\s*/data/data/com\.termux/files/home/\.termux"""),
        Regex(""":\(\)\s*\{""")
    )

    fun isHighRisk(command: String, arguments: List<String> = emptyList()): Boolean {
        val full = if (arguments.isEmpty()) command.trim() else "${command.trim()} ${arguments.joinToString(" ")}"
        return HIGH_RISK_PATTERNS.any { it.containsMatchIn(full) }
    }

    data class RunCommandIntentSpec(
        val action: String,
        val targetPackage: String,
        val targetClass: String,
        val executablePath: String,
        val arguments: Array<String>,
        val workdir: String?,
        val background: Boolean
    )

    fun buildIntentSpec(proposal: TermuxProposal): RunCommandIntentSpec {
        val trimmedCmd = proposal.command.trim()
        val isDirectTermuxBinary = trimmedCmd.startsWith(TERMUX_BIN_PREFIX) &&
            !trimmedCmd.contains(' ') &&
            !trimmedCmd.contains('|') &&
            !trimmedCmd.contains(';') &&
            !trimmedCmd.contains('&')

        val executablePath: String
        val args: Array<String>

        if (isDirectTermuxBinary) {
            executablePath = trimmedCmd
            args = proposal.arguments.toTypedArray()
        } else {
            // Execute via Termux login bash so PATH and shell arguments behave as displayed
            executablePath = TERMUX_BASH_PATH
            args = arrayOf("-lc", proposal.fullCommandLine())
        }

        return RunCommandIntentSpec(
            action = ACTION_RUN_COMMAND,
            targetPackage = TERMUX_PACKAGE,
            targetClass = TERMUX_SERVICE_CLASS,
            executablePath = executablePath,
            arguments = args,
            workdir = proposal.workdir.trim().takeIf { it.isNotEmpty() },
            background = proposal.background
        )
    }
}
