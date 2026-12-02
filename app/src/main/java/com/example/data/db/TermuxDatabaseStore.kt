package com.example.data.db

import android.content.Context
import com.example.model.TermuxExecutionKind
import com.example.model.TermuxPackageInfo
import com.example.model.TermuxRepoInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.json.JSONArray

class TermuxDatabaseStore(context: Context) {

    private val db = DeskDroidDatabase.getInstance(context)
    private val catalogDao = db.termuxCatalogDao()
    private val sessionDao = db.terminalSessionDao()

    val packagesFlow: Flow<List<TermuxPackageInfo>> =
        catalogDao.observePackages().map { rows -> rows.map(::entityToPackage) }

    val reposFlow: Flow<List<TermuxRepoInfo>> =
        catalogDao.observeRepos().map { rows -> rows.map(::entityToRepo) }

    val envVarsFlow: Flow<Map<String, String>> =
        catalogDao.observeEnvVars().map { rows -> rows.associate { it.key to it.value } }

    val aliasesFlow: Flow<Map<String, String>> =
        catalogDao.observeAliases().map { rows -> rows.associate { it.name to it.command } }

    suspend fun getAllPackages(): List<TermuxPackageInfo> = withContext(Dispatchers.IO) {
        catalogDao.getAllPackagesOnce().map(::entityToPackage)
    }

    fun getAllPackagesBlocking(): List<TermuxPackageInfo> = runBlocking(Dispatchers.IO) {
        catalogDao.getAllPackagesOnce().map(::entityToPackage)
    }

    suspend fun getInstalledPackages(): List<TermuxPackageInfo> = withContext(Dispatchers.IO) {
        catalogDao.getInstalledPackagesOnce().map(::entityToPackage)
    }

    fun getInstalledPackagesBlocking(): List<TermuxPackageInfo> = runBlocking(Dispatchers.IO) {
        catalogDao.getInstalledPackagesOnce().map(::entityToPackage)
    }

    suspend fun getPackage(name: String): TermuxPackageInfo? = withContext(Dispatchers.IO) {
        catalogDao.getPackageByName(name)?.let(::entityToPackage)
    }

    suspend fun searchPackages(query: String, limit: Int = 200): List<TermuxPackageInfo> =
        withContext(Dispatchers.IO) {
            if (query.isBlank()) {
                catalogDao.getAllPackagesOnce().take(limit).map(::entityToPackage)
            } else {
                catalogDao.searchPackages(query.trim(), limit).map(::entityToPackage)
            }
        }

    suspend fun seedDefaultCatalogAndReposIfEmpty(
        defaults: List<TermuxPackageInfo>,
        defaultRepos: List<TermuxRepoInfo>
    ) = withContext(Dispatchers.IO) {
        if (catalogDao.getReposOnce().isEmpty()) {
            defaultRepos.forEach { catalogDao.upsertRepo(repoToEntity(it)) }
        }
        val existing = catalogDao.getAllPackagesOnce().associateBy { it.name }
        if (existing.isEmpty()) {
            catalogDao.upsertPackages(defaults.map(::packageToEntity))
        } else {
            val missing = defaults.filter { it.name !in existing }
            if (missing.isNotEmpty()) {
                catalogDao.upsertPackages(missing.map(::packageToEntity))
            }
        }
    }

    suspend fun syncCatalogPreservingInstalled(
        remotePackages: List<TermuxPackageInfo>,
        fallbackDefaults: List<TermuxPackageInfo>,
        repoInfo: TermuxRepoInfo
    ) = withContext(Dispatchers.IO) {
        val currentMap = catalogDao.getAllPackagesOnce().associateBy { it.name }
        val merged = linkedMapOf<String, TermuxPackageInfo>()
        fallbackDefaults.forEach { def ->
            merged[def.name] = def
        }
        remotePackages.forEach { remote ->
            val builtin = merged[remote.name]
            val kind = when {
                builtin != null && remote.executionKind == TermuxExecutionKind.ELF_REQUIRES_PROOT ->
                    TermuxExecutionKind.HYBRID
                builtin != null -> builtin.executionKind
                else -> remote.executionKind
            }
            merged[remote.name] = remote.copy(
                isCore = builtin?.isCore == true || remote.isCore,
                executionKind = kind,
                provides = if (remote.provides.isNotEmpty()) remote.provides else builtin?.provides.orEmpty()
            )
        }
        val now = System.currentTimeMillis()
        val finalEntities = merged.values.map { pkg ->
            val old = currentMap[pkg.name]
            val installed = old?.isInstalled == true || pkg.isInstalled
            val instVer = old?.installedVersion ?: pkg.installedVersion
            val instFiles = old?.installedFilesJson ?: encodeList(pkg.installedFiles)
            packageToEntity(
                pkg.copy(
                    isInstalled = installed,
                    installedVersion = if (installed) instVer ?: pkg.version else null,
                    updatedAt = now
                )
            ).copy(installedFilesJson = instFiles)
        }
        catalogDao.replaceCatalogInChunks(finalEntities)
        catalogDao.upsertRepo(repoToEntity(repoInfo.copy(packageCount = finalEntities.size)))
    }

    suspend fun upsertPackage(pkg: TermuxPackageInfo) = withContext(Dispatchers.IO) {
        catalogDao.upsertPackage(packageToEntity(pkg.copy(updatedAt = System.currentTimeMillis())))
    }

    suspend fun upsertPackages(packages: List<TermuxPackageInfo>) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        packages.chunked(250).forEach { chunk ->
            catalogDao.upsertPackages(chunk.map { packageToEntity(it.copy(updatedAt = now)) })
        }
    }

    suspend fun getRepos(): List<TermuxRepoInfo> = withContext(Dispatchers.IO) {
        catalogDao.getReposOnce().map(::entityToRepo)
    }

    suspend fun upsertRepo(repo: TermuxRepoInfo) = withContext(Dispatchers.IO) {
        catalogDao.upsertRepo(repoToEntity(repo))
    }

    suspend fun getEnvVars(): Map<String, String> = withContext(Dispatchers.IO) {
        catalogDao.getEnvVarsOnce().associate { it.key to it.value }
    }

    fun getEnvVarsBlocking(): Map<String, String> = runBlocking(Dispatchers.IO) {
        catalogDao.getEnvVarsOnce().associate { it.key to it.value }
    }

    suspend fun seedEnvVarsIfEmpty(defaults: Map<String, String>) = withContext(Dispatchers.IO) {
        if (catalogDao.getEnvVarsOnce().isEmpty() && defaults.isNotEmpty()) {
            val now = System.currentTimeMillis()
            catalogDao.upsertEnvVars(defaults.map { (k, v) -> TermuxEnvVarEntity(k, v, now) })
        }
    }

    suspend fun setEnvVar(key: String, value: String) = withContext(Dispatchers.IO) {
        catalogDao.upsertEnvVar(TermuxEnvVarEntity(key, value, System.currentTimeMillis()))
    }

    suspend fun removeEnvVar(key: String) = withContext(Dispatchers.IO) {
        catalogDao.deleteEnvVar(key)
    }

    suspend fun getAliases(): Map<String, String> = withContext(Dispatchers.IO) {
        catalogDao.getAliasesOnce().associate { it.name to it.command }
    }

    fun getAliasesBlocking(): Map<String, String> = runBlocking(Dispatchers.IO) {
        catalogDao.getAliasesOnce().associate { it.name to it.command }
    }

    suspend fun seedAliasesIfEmpty(defaults: Map<String, String>) = withContext(Dispatchers.IO) {
        if (catalogDao.getAliasesOnce().isEmpty() && defaults.isNotEmpty()) {
            val now = System.currentTimeMillis()
            catalogDao.upsertAliases(defaults.map { (k, v) -> TermuxAliasEntity(k, v, now) })
        }
    }

    suspend fun setAlias(name: String, command: String) = withContext(Dispatchers.IO) {
        catalogDao.upsertAlias(TermuxAliasEntity(name, command, System.currentTimeMillis()))
    }

    suspend fun removeAlias(name: String) = withContext(Dispatchers.IO) {
        catalogDao.deleteAlias(name)
    }

    suspend fun getHistory(): List<String> = withContext(Dispatchers.IO) {
        sessionDao.getHistoryCommandsOnce()
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        sessionDao.clearHistory()
    }

    private fun entityToPackage(e: TermuxPackageEntity): TermuxPackageInfo = TermuxPackageInfo(
        name = e.name,
        version = e.version,
        section = e.section,
        description = e.description,
        sizeKb = e.sizeKb,
        installedSizeKb = e.installedSizeKb,
        dependencies = decodeList(e.dependenciesJson),
        provides = decodeList(e.providesJson),
        filenameUrl = e.filenameUrl,
        sha256 = e.sha256,
        homepage = e.homepage,
        executionKind = runCatching { TermuxExecutionKind.valueOf(e.executionKind) }
            .getOrDefault(TermuxExecutionKind.BUILTIN_ENGINE),
        isCore = e.isCore,
        isInstalled = e.isInstalled,
        installedVersion = e.installedVersion,
        installedFiles = decodeList(e.installedFilesJson),
        updatedAt = e.updatedAt
    )

    private fun packageToEntity(p: TermuxPackageInfo): TermuxPackageEntity = TermuxPackageEntity(
        name = p.name,
        version = p.version,
        installedVersion = p.installedVersion,
        section = p.section,
        description = p.description,
        sizeKb = p.sizeKb,
        installedSizeKb = p.installedSizeKb,
        dependenciesJson = encodeList(p.dependencies),
        providesJson = encodeList(p.provides),
        filenameUrl = p.filenameUrl,
        sha256 = p.sha256,
        homepage = p.homepage,
        executionKind = p.executionKind.name,
        isCore = p.isCore,
        isInstalled = p.isInstalled,
        installedFilesJson = encodeList(p.installedFiles),
        updatedAt = p.updatedAt
    )

    private fun entityToRepo(e: TermuxRepoEntity): TermuxRepoInfo = TermuxRepoInfo(
        id = e.id,
        url = e.url,
        distribution = e.distribution,
        component = e.component,
        enabled = e.enabled,
        lastSyncedAt = e.lastSyncedAt,
        packageCount = e.packageCount
    )

    private fun repoToEntity(r: TermuxRepoInfo): TermuxRepoEntity = TermuxRepoEntity(
        id = r.id,
        url = r.url,
        distribution = r.distribution,
        component = r.component,
        enabled = r.enabled,
        lastSyncedAt = r.lastSyncedAt,
        packageCount = r.packageCount
    )

    private fun encodeList(items: List<String>): String = JSONArray(items).toString()

    private fun decodeList(raw: String): List<String> {
        if (raw.isBlank() || raw == "[]") return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }
}
