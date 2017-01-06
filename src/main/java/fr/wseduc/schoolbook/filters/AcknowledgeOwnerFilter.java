package fr.wseduc.schoolbook.filters;

import fr.wseduc.schoolbook.SchoolBook;
import fr.wseduc.webutils.http.Binding;
import org.entcore.common.http.filter.ResourcesProvider;
import org.entcore.common.sql.Sql;
import org.entcore.common.sql.SqlResult;
import org.entcore.common.user.UserInfos;
import org.vertx.java.core.Handler;
import org.vertx.java.core.eventbus.Message;
import org.vertx.java.core.http.HttpServerRequest;
import org.vertx.java.core.json.JsonArray;
import org.vertx.java.core.json.JsonObject;

public class AcknowledgeOwnerFilter implements ResourcesProvider{
    private Sql sql;
    private String schema;

    public AcknowledgeOwnerFilter() {
        this.sql = Sql.getInstance();
        this.schema = SchoolBook.SCHEMA  + ".";
    }

    @Override
    public void authorize(final HttpServerRequest request, Binding binding, UserInfos user, final Handler<Boolean> handler) {
        final String wordId = request.params().get("wordId");
        final String studentId = request.params().get("studentId");

        if( wordId == null || studentId == null || wordId.trim().isEmpty() || studentId.trim().isEmpty() ||
                user == null || user.getChildrenIds() == null){
            handler.handle(false);
            return;
        }

        if(!user.getChildrenIds().contains(studentId)){
            handler.handle(false);
            return;
        }

        final String query =
                "SELECT count(w.id) FROM " + schema + "word AS w INNER JOIN " + schema + "word_user_recipient AS wur ON (w.id=wur.word_id) " +
                        "WHERE w.id = ? AND wur.user_id = ? AND NOT EXISTS (" +
                        " SELECT 1 FROM " + schema + "acknowledgment AS a WHERE a.parent_id = ? AND a.student_id = ? AND a.word_id = ?" +
                        ")";

        final JsonArray values = new JsonArray()
                .add(Sql.parseId(wordId))
                .add(studentId)
                .add(user.getUserId())
                .add(studentId)
                .add(Sql.parseId(wordId));

        request.pause();

        sql.prepared(query, values,
                new Handler<Message<JsonObject>>() {
                    @Override
                    public void handle(Message<JsonObject> sqlResult) {
                        request.resume();
                        Long count = SqlResult.countResult(sqlResult);
                        handler.handle(count != null && count == 1);
                    }
                });
    }
}