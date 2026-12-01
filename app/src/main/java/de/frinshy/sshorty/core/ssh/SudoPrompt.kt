package de.frinshy.sshorty.core.ssh

/** sudo's default prompt (`[sudo] password for user: `), or the plain `Password:` some systems use. */
private val SudoPromptPattern = Regex("""^(\[sudo] password for [^:]*|Password): ?$""")

/**
 * Whether [line], the output after the last line break, is sudo asking for a password. Only sudo's
 * own prompts count, so the saved password is never typed into another program's prompt.
 */
internal fun isSudoPrompt(line: String): Boolean = SudoPromptPattern.matches(line.trimStart('\r'))
