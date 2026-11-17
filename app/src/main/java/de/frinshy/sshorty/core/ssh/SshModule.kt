package de.frinshy.sshorty.core.ssh

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class SshModule {

    @Binds
    abstract fun bindSshExecutor(executor: SshlibExecutor): SshExecutor

    @Binds
    abstract fun bindReachabilityChecker(checker: SocketReachabilityChecker): ReachabilityChecker
}
