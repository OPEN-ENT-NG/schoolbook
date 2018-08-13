package fr.wseduc.schoolbook.service.impl;


import org.entcore.common.sql.Sql;
import org.entcore.common.sql.SqlResult;
import org.entcore.common.sql.SqlStatementsBuilder;
import org.entcore.common.user.RepositoryEvents;

import fr.wseduc.schoolbook.SchoolBook;
import fr.wseduc.webutils.Either;
import io.vertx.core.Handler;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.core.logging.Logger;
import io.vertx.core.logging.LoggerFactory;

public class SchoolBookRepositoryEvents implements RepositoryEvents{

    private static final Logger log = LoggerFactory.getLogger(SchoolBookRepositoryEvents.class);

    @Override
    public void exportResources(String exportId, String userId, JsonArray groups, String exportPath, String locale, String host, Handler<Boolean> handler) {
        log.warn("[SchoolBookRepositoryEvents] exportResources is not implemented");
    }

    @Override
    public void deleteGroups(JsonArray groups) {
    	if(groups != null && groups.size() > 0) {
			final JsonArray gIds = new fr.wseduc.webutils.collections.JsonArray();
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

        if(users == null || users.size() == 0){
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
			  	  , new fr.wseduc.webutils.collections.JsonArray().add(SchoolBook.MANAGE_RIGHT_ACTION));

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