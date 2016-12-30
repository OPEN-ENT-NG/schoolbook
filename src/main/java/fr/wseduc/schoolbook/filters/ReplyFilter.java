package fr.wseduc.schoolbook.filters;


import fr.wseduc.webutils.Either;
import fr.wseduc.webutils.http.Binding;
import org.entcore.common.http.filter.ResourcesProvider;
import org.entcore.common.sql.Sql;
import org.entcore.common.sql.SqlResult;
import org.entcore.common.user.UserInfos;
import org.vertx.java.core.Handler;
import org.vertx.java.core.http.HttpServerRequest;
import org.vertx.java.core.json.JsonArray;
import org.vertx.java.core.json.JsonObject;

import static fr.wseduc.webutils.request.RequestUtils.bodyToJson;

public class ReplyFilter implements ResourcesProvider{

    private Sql sql;

    public ReplyFilter() {
        this.sql = Sql.getInstance();
    }

    @Override
    public void authorize(final HttpServerRequest request, final Binding binding, final UserInfos user, final Handler<Boolean> handler) {

        final String wordId = request.params().get("id");
        if(wordId == null || wordId.trim().isEmpty()){
            handler.handle(false);
            return;
        }

        bodyToJson(request, new Handler<JsonObject>() {
            @Override
            public void handle(JsonObject content) {
                if(!content.containsField("studentId") || !content.containsField("text")){
                    handler.handle(false);
                    return;
                }
                final String studentId = content.getString("studenId");
                if( studentId == null || studentId.trim().isEmpty()) {
                    handler.handle(false);
                    return;
                }

                if(!user.getChildrenIds().contains(studentId)){
                    handler.handle(false);
                    return;
                }

                final String query =
                        "SELECT count(*) AS number FROM schoolbook.word_user_recipient AS ur, schoolbook.word AS w" +
                        "WHERE w.id = ? AND w.reply = ? AND ur.user_id = ? AND ur.word_id = ? AND NOT EXISTS (" +
                        "SELECT * FROM schoolbook.response AS r WHERE r.parent_id = ? AND r.student_id = ? AND r.word_id = ?" +
                        ")";

                final JsonArray values = new JsonArray()
                        .add(wordId)
                        .add(true)
                        .add(user.getUserId())
                        .add(wordId)
                        .add(user.getUserId())
                        .add(studentId)
                        .add(wordId);

                request.pause();

                sql.prepared(query, values, SqlResult.validUniqueResultHandler(new Handler<Either<String, JsonObject>>() {
                    @Override
                    public void handle(Either<String, JsonObject> event) {
                        request.resume();
                        if (event.isLeft()) {
                            handler.handle(false);
                            return;
                        }
                        int count = event.right().getValue().getInteger("number", 0);
                        handler.handle(count == 1);
                    }
                }));
            }
        });



    }
}