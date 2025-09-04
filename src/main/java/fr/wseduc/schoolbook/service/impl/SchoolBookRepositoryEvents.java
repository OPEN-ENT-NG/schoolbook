package fr.wseduc.schoolbook.service.impl;


import io.vertx.core.Vertx;
import org.apache.commons.lang3.tuple.Pair;
import org.entcore.common.service.impl.SqlRepositoryEvents;
import org.entcore.common.sql.Sql;
import org.entcore.common.sql.SqlResult;
import org.entcore.common.sql.SqlStatementsBuilder;
import org.entcore.common.user.ExportResourceResult;

import fr.wseduc.schoolbook.SchoolBook;
import fr.wseduc.webutils.Either;
import io.vertx.core.Handler;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.core.logging.Logger;
import io.vertx.core.logging.LoggerFactory;
import org.entcore.common.user.UserUtils;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.apache.commons.lang3.tuple.Pair.of;

public class SchoolBookRepositoryEvents extends SqlRepositoryEvents{

    public SchoolBookRepositoryEvents(Vertx vertx) {
        super(vertx);
        this.mainResourceName = "word";
    }

    private static final Logger log = LoggerFactory.getLogger(SchoolBookRepositoryEvents.class);

    @Override
    public void exportResources(JsonArray resourcesIds, boolean exportDocuments, boolean exportSharedResources, String exportId, String userId,
                                JsonArray groups, String exportPath, String locale, String host, Handler<ExportResourceResult> handler) {
            UserUtils.getSessionByUserId(vertx.eventBus(), userId, session -> {
                JsonArray childrenIds = new JsonArray(UserUtils.sessionToUserInfos(session).getChildrenIds());
                exportResources(resourcesIds, exportDocuments, exportSharedResources, exportId,userId,childrenIds,groups,exportPath,locale,host,
                        result -> handler.handle(new ExportResourceResult(result.getKey(), result.getValue())));
            });
    }

    private void exportResources(JsonArray resourcesIds, boolean exportDocuments, boolean exportSharedResources, String exportId, String userId,
                                 JsonArray childrenIds, JsonArray groups, String exportPath, String locale, String host, Handler<Pair<Boolean, String>> handler) {

        final HashMap<String,JsonArray> queries = new HashMap<String, JsonArray>();

        final String acknowledgmentTable = "schoolbook.acknowledgment",
                groupsTable = "schoolbook.groups",
                membersTable = "schoolbook.members",
                responseTable = "schoolbook.response",
                usersTable = "schoolbook.users",
                wordTable = "schoolbook.word",
                word_sharesTable = "schoolbook.word_shares",
                word_statsTable = "schoolbook.word_stats",
                word_user_recipientTable = "schoolbook.word_user_recipient";

        JsonArray params = new JsonArray().add(userId).add(userId).addAll(groups).add(userId).addAll(childrenIds);
        JsonArray resourcesIdsAndParams = params;
        String resourcesList = "";

        if(resourcesIds != null)
        {
            resourcesIdsAndParams = new JsonArray().addAll(resourcesIds).addAll(params);
            resourcesList = Sql.listPrepared(resourcesIds);
        }

        String queryWord =
                "SELECT DISTINCT word.* " +
                        "FROM " + wordTable + " " +
                        "LEFT JOIN " + word_sharesTable + " wordS ON word.id = wordS.resource_id " +
						(exportSharedResources == true ? "" : "AND 0 = 1 ") +
                        "LEFT JOIN " + membersTable + " mem ON wordS.member_id = mem.id " +
                        "LEFT JOIN " + word_user_recipientTable + " wordUR ON word.id = wordUR.word_id " +
                        "WHERE " +
                          (resourcesIds != null ? ("word.id IN " + resourcesList + " AND ") : "") +
                          "(word.owner = ? " +
                          "OR mem.user_id = ? " +
                          ((groups != null && !groups.isEmpty()) ? "OR mem.group_id IN " + Sql.listPrepared(groups.getList()) : "") + " " +
                          "OR wordUR.user_id = ? " +
                          ((childrenIds != null && !childrenIds.isEmpty()) ? "OR wordUR.user_id IN " + Sql.listPrepared(childrenIds.getList()) : "") + ")";
        queries.put(wordTable,new SqlStatementsBuilder().prepared(queryWord, resourcesIdsAndParams).build());

        String queryResponse =
                "SELECT DISTINCT res.* " +
                        "FROM " + responseTable + " res " +
                        "WHERE res.word_id IN (" + queryWord.replace("*","id") + ")";
        queries.put(responseTable,new SqlStatementsBuilder().prepared(queryResponse, resourcesIdsAndParams).build());

        AtomicBoolean exported = new AtomicBoolean(false);

        createExportDirectory(exportPath, locale, new Handler<String>() {
            @Override
            public void handle(String path) {
                if (path != null) {
                    exportTables(queries, new JsonArray(), null, exportDocuments, path, exported, e -> handler.handle(of(e, path)));
                }
                else {
                    handler.handle(of(false, null));
                }
            }
        });
    }

    @Override
    public void importResources(String importId, String userId, String userLogin, String username, String importPath, String locale,
        String host, boolean forceImportAsDuplication, Handler<JsonObject> handler)
    {
        // We first need to recreate members and users rows
        SqlStatementsBuilder builder = new SqlStatementsBuilder();
        builder.prepared("INSERT INTO schoolbook.users (id, user_name) VALUES (?,?) ON CONFLICT DO NOTHING",
                new JsonArray().add(userId).add(username));
        builder.prepared("INSERT INTO schoolbook.members (id, user_id) VALUES (?,?) ON CONFLICT DO NOTHING",
                new JsonArray().add(userId).add(userId));

        sql.transaction(builder.build(), message -> {
            if ("ok".equals(message.body().getString("status"))) {

                List<String> tables = new ArrayList<>(Arrays.asList("word", "response"));
                Map<String,String> tablesWithId = new HashMap<>();
                tablesWithId.put("word", "DEFAULT");
                tablesWithId.put("response", "DEFAULT");

                importTables(importPath, "schoolbook", tables, tablesWithId, userId, username, locale, new SqlStatementsBuilder(),
                    forceImportAsDuplication, handler);
            } else {
                log.error(title	+ " : Failed to create users/members for import." + message.body().getString("message"));
                handler.handle(new JsonObject().put("status", "error"));
            }
        });

    }

    @Override
    public JsonArray transformResults(JsonArray fields, JsonArray results, String userId, String username, SqlStatementsBuilder builder,
        String table, boolean forceImportAsDuplication, String duplicationSuffix) {

        final int indexOwner = fields.getList().indexOf("owner");
        final int indexWord = fields.getList().indexOf("word_id");
        final int indexStudent = fields.getList().indexOf("student_id");


        results.forEach(res -> {
            JsonArray ja = (JsonArray) res;

            if (table.equals("word")) {
                ja.getList().set(indexOwner, userId);
            } else {
                builder.prepared("INSERT INTO schoolbook.users (id) VALUES (?), (?) ON CONFLICT DO NOTHING",
                        new JsonArray().add(ja.getString(indexOwner)).add(ja.getString(indexStudent)));
                builder.prepared("INSERT INTO schoolbook.members (id, user_id) VALUES (?,?), (?,?) ON CONFLICT DO NOTHING",
                        new JsonArray().add(ja.getString(indexOwner)).add(ja.getString(indexOwner))
                                .add(ja.getString(indexStudent)).add(ja.getString(indexStudent)));
                builder.prepared("INSERT INTO schoolbook.word_user_recipient (word_id, user_id) VALUES (?,?) ON CONFLICT DO NOTHING",
                        new JsonArray().add(ja.getInteger(indexWord)).add(ja.getString(indexStudent)));
            }

        });

        final int indexId = fields.getList().indexOf("id");
        Collections.sort(results.getList(), (a,b) -> new JsonArray((List)a).getInteger(indexId).compareTo(new JsonArray((List)b).getInteger(indexId)));

        return results;
    }

    @Override
    public void deleteGroups(JsonArray groups) {
		if(groups == null)
            return;

		for(int i = groups.size(); i-- > 0;)
		{
			if(groups.hasNull(i))
				groups.remove(i);
			else if (groups.getJsonObject(i) != null && groups.getJsonObject(i).getString("group") == null)
				groups.remove(i);
        }

    	if(groups.size() > 0) {
			final JsonArray gIds = new JsonArray();
			for (Object o : groups) {
				if (!(o instanceof JsonObject)) continue;
				final JsonObject j = (JsonObject) o;
				gIds.add(j.getString("group"));
			}
            if (gIds.size() > 0) {
                // Delete the groups. Cascade delete : delete from members and word_shares too
                Sql.getInstance().prepared("DELETE FROM schoolbook.groups WHERE id IN " + Sql.listPrepared(gIds.getList())
                        , gIds, SqlResult.validRowsResultHandler(new Handler<Either<String, JsonObject>>() {
                    @Override
                    public void handle(Either<String, JsonObject> event) {
                        if (event.isRight()) {
                            log.info("[SchoolBookRepositoryEvents][deleteGroups]The groups and their shares are deleted");
                        } else {
                            log.error("[SchoolBookRepositoryEvents][deleteGroups] Error deleting the groups and their shares. Message : " + event.left().getValue());
                        }
                    }
                }));
            }
		} else {
			log.warn("[SchoolBookRepositoryEvents][deleteGroups] groups is null or empty");
		}
    }

    @Override
    public void deleteUsers(JsonArray users) {

        if(users == null){
            log.warn("[SchoolBookRepositoryEvents][deleteUsers] users is empty");
            return;
        }
		for(int i = users.size(); i-- > 0;)
		{
			if(users.hasNull(i))
				users.remove(i);
            else if (users.getJsonObject(i) != null && users.getJsonObject(i).getString("id") == null)
                users.remove(i);
		}
        if(users.size() == 0)
        {
            log.warn("[SchoolBookRepositoryEvents][deleteUsers] users is empty");
            return;
        }

        final JsonArray userIds = new JsonArray();
        for (Object obj : users){
            JsonObject j = (JsonObject)obj;
            userIds.add(j.getString("id"));
        }

        SqlStatementsBuilder builder = new SqlStatementsBuilder();
        // Remove all word shares from word_shares table
        builder.prepared("DELETE FROM schoolbook.word_shares WHERE member_id IN " + Sql.listPrepared(userIds.getList()), userIds);
		// Delete users (Set deleted = true in users table)
        builder.prepared("UPDATE schoolbook.users SET deleted = true WHERE id IN " + Sql.listPrepared(userIds.getList()), userIds);
        // Delete all words where the owner is deleted and no manager rights shared on these resources
        builder.prepared("DELETE FROM schoolbook.word " +
				  " USING (" +
					  " SELECT DISTINCT t.id, count(ts.member_id) AS managers" +
					  " FROM schoolbook.word AS t" +
					  " LEFT OUTER JOIN schoolbook.word_shares AS ts ON t.id = ts.resource_id AND ts.action = ?" +
					  " LEFT OUTER JOIN schoolbook.users AS u ON t.owner = u.id" +
					  " WHERE u.deleted = true" +
					  " GROUP BY t.id" +
				 " ) a" +
				 " WHERE schoolbook.word.id = a.id" +
				 " AND a.managers = 0"
			  	  , new JsonArray().add(SchoolBook.MANAGE_RIGHT_ACTION));

        Sql.getInstance().transaction(builder.build(), SqlResult.validRowsResultHandler(new Handler<Either<String, JsonObject>>() {
            @Override
            public void handle(Either<String, JsonObject> event) {
                if(event.isRight()){
                    log.info("[SchoolBookRepositoryEvents][deleteUsers] The words created by users are deleted");
                }else{
                    log.error("[SchoolBookRepositoryEvents][deleteUsers] Error deleting the words created by users. " +
                            "Message : " + event.left().getValue());
                }
            }
        }));
    }
}