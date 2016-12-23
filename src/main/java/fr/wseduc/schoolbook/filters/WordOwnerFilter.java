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

import java.util.List;

public class WordOwnerFilter implements ResourcesProvider {

    private Sql sql;

    public WordOwnerFilter(){
        this.sql = Sql.getInstance();
    }

    @Override
    public void authorize(HttpServerRequest request, Binding binding, UserInfos user, Handler<Boolean> handler) {

        final List<String> wordIds = request.params().getAll("id");
        if(wordIds == null || wordIds.isEmpty()){
            handler.handle(false);
            return;
        }

        JsonArray values = new JsonArray()
                .add(user.getUserId());
        for(String id : wordIds)
            values.add(id);

        String query =
                "SELECT count(distinct uw) AS number FROM schoolbook.word uw " +
                "WHERE uw.owner = ? AND uw.id IN " + Sql.listPrepared(wordIds.toArray());

        request.pause();

        sql.prepared(query, values, SqlResult.validUniqueResultHandler(new Handler<Either<String, JsonObject>>() {
            @Override
            public void handle(Either<String, JsonObject> event) {
                request.resume();

                if(event.isLeft()){
                    handler.handle(false);
                    return;
                }

                int count = event.right().getValue().getInteger("number", 0);
                handler.handle(count == wordIds.size());
            }
        }));
    }
}
