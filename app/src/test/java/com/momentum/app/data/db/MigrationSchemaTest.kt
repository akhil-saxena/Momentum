package com.momentum.app.data.db

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Checks every migration from 5 to 6 onwards against the schemas Room exported, and that every later schema
 * version has a migration of its own: every table, column and
 * index that version 6 has and version 5 lacks must be created by the migration, in the
 * exact form Room expects. A mismatch here is a crash on upgrade for existing users, which a
 * fresh install never shows.
 *
 * It reads the migration's SQL from the source file, since running it needs a device.
 */
class MigrationSchemaTest {
    private val schemaDir = File("schemas/com.momentum.app.data.db.MomentumDatabase")

    /** The migration source with Kotlin's string joins removed, so SQL split over lines reads whole. */
    private val migrationSql: String = File("src/main/java/com/momentum/app/data/db/MomentumDatabase.kt")
        .readText()
        .substringAfter("MIGRATION_5_6")
        .replace(Regex("\"\\s*\\+\\s*\""), "")

    private fun entities(version: Int): Map<String, JsonObject> =
        JsonParser.parseString(File(schemaDir, "$version.json").readText()).asJsonObject
            .getAsJsonObject("database").getAsJsonArray("entities")
            .associate { it.asJsonObject.get("tableName").asString to it.asJsonObject }

    private fun JsonObject.sql(key: String, table: String) =
        get(key).asString.replace("\${TABLE_NAME}", table)

    /** Each exported version from 6 on, paired with the one before it. */
    private val steps: List<Pair<Int, Int>> = schemaDir.listFiles { f -> f.name.endsWith(".json") }!!
        .map { it.name.removeSuffix(".json").toInt() }.filter { it > 5 }.sorted().map { it - 1 to it }

    @Test
    fun `every new table is created exactly as the schema defines it`() {
        var checked = 0
        steps.forEach { (from, to) ->
            val before = entities(from)
            entities(to).filterKeys { it !in before }.forEach { (table, entity) ->
                val create = entity.sql("createSql", table)
                assertTrue("Migration does not create `$table` as: $create", migrationSql.contains(create))
                entity.getAsJsonArray("indices")?.forEach { index ->
                    val createIndex = index.asJsonObject.sql("createSql", table)
                    assertTrue("Migration does not create index: $createIndex", migrationSql.contains(createIndex))
                }
                checked++
            }
        }
        assertTrue("Expected version 6 to add tables", checked > 0)
    }

    @Test
    fun `every new column on an existing table is added with the schema's type`() {
        steps.forEach { (from, to) ->
            val before = entities(from)
            var checked = 0
            entities(to).filterKeys { it in before }.forEach { (table, entity) ->
                val old = before.getValue(table).getAsJsonArray("fields").map { it.asJsonObject.get("columnName").asString }
                entity.getAsJsonArray("fields").map { it.asJsonObject }
                    .filter { it.get("columnName").asString !in old }
                    .forEach { field ->
                        val column = field.get("columnName").asString
                        val type = field.get("affinity").asString
                        val notNull = if (field.get("notNull").asBoolean) " NOT NULL" else ""
                        val expected = "ALTER TABLE $table ADD COLUMN $column $type$notNull"
                        // The statement must end there or go on to a default, not to a longer column name.
                        assertTrue(
                            "Migration is missing: $expected",
                            Regex(Regex.escape(expected) + "(\\\"| DEFAULT)").containsMatchIn(migrationSql),
                        )
                        checked++
                    }
            }
            assertTrue("Expected version $to to add columns to existing tables", checked > 0)
        }
    }

    @Test
    fun `no table or column is dropped from one version to the next`() {
        steps.forEach { (from, to) ->
            val after = entities(to)
            entities(from).forEach { (table, entity) ->
                assertTrue("Table `$table` was dropped in version $to without a migration step", table in after)
                val kept = after.getValue(table).getAsJsonArray("fields").map { it.asJsonObject.get("columnName").asString }
                entity.getAsJsonArray("fields").forEach {
                    val column = it.asJsonObject.get("columnName").asString
                    assertTrue("Column `$table.$column` was dropped in version $to without a migration step", column in kept)
                }
            }
        }
    }

    @Test
    fun `every exported schema version after 5 has a migration registered`() {
        val versions = schemaDir.listFiles { f -> f.name.endsWith(".json") }!!
            .map { it.name.removeSuffix(".json").toInt() }.sorted()
        val source = File("src/main/java/com/momentum/app/data/db/MomentumDatabase.kt").readText()
        val module = File("src/main/java/com/momentum/app/di/DatabaseModule.kt").readText()
        versions.filter { it > 5 }.forEach { version ->
            val name = "MIGRATION_${version - 1}_$version"
            assertTrue("Schema version $version has no $name", source.contains("val $name"))
            assertTrue("$name is not registered with the database builder", module.contains(name))
        }
        // The version the code declares is the newest schema that was exported.
        assertTrue(
            "Database version and exported schemas disagree",
            source.contains("version = ${versions.last()},"),
        )
    }
}
