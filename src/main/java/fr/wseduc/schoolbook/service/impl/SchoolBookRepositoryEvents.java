package fr.wseduc.schoolbook.service.impl;


import fr.wseduc.webutils.Either;
import org.entcore.common.sql.Sql;
import org.entcore.common.sql.SqlResult;
import org.entcore.common.sql.SqlStatementsBuilder;
import org.entcore.common.user.RepositoryEvents;
import org.vertx.java.core.Handler;
import org.vertx.java.core.json.JsonArray;
import org.vertx.java.core.json.JsonObject;
import org.vertx.java.core.logging.Logger;
import org.vertx.java.core.logging.impl.LoggerFactory;

public class SchoolBookRepositoryEvents implements RepositoryEvents{

    private static final Logger log = LoggerFactory.getLogger(SchoolBookRepositoryEvents.class);

    @Override
    public void exportResources(String exportId, String userId, JsonArray groups, String exportPath, String locale, String host, Handler<Boolean> handler) {
        log.warn("[SchoolBookRepositoryEvents] exportResources is not implemented");
    }

    @Override
    public void deleteGroups(JsonArray groups) {
        log.warn("[SchoolBookRepositoryEvents] exportResources is not implemented");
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

        builder.prepared("DELETE FROM schoolbook.word WHERE owner IN" + Sql.listPrepared(userIds.toArray()), userIds);

        builder.prepared("DELETE FROM schoolbook.users AS u" +
                " WHERE NOT EXISTS (SELECT 1 FROM schoolbook.acknowledgment WHERE owner = u.id OR student_id = u.id)" +
                " AND NOT EXISTS (SELECT 1 FROM schoolbook.response WHERE owner = u.id OR student_id = u.id)" +
                " AND NOT EXISTS (SELECT 1 FROM schoolbook.word_user_recipient WHERE user_id=u.id)" +
                " AND id IN" + Sql.listPrepared(userIds.toArray()), userIds);

        builder.prepared("UPDATE schoolbook.users SET deleted = true WHERE id IN " + Sql.listPrepared(userIds.toArray()), userIds);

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