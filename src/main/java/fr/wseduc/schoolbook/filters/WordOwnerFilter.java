package fr.wseduc.schoolbook.filters;


import fr.wseduc.webutils.Either;
import fr.wseduc.webutils.http.Binding;
import org.entcore.common.http.filter.ResourcesProvider;
import org.entcore.common.sql.Sql;
import org.entcore.common.sql.SqlConf;
import org.entcore.common.sql.SqlConfs;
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
    public void authorize(final HttpServerRequest request, Binding binding, UserInfos user, final Handler<Boolean> handler) {
        final SqlConf conf = SqlConfs.getConf(binding.getServiceMethod().substring(0, binding.getServiceMethod().indexOf('|')));

        final List<String> wordIds = request.params().getAll("id");
        if(wordIds == null || wordIds.isEmpty()){
            handler.handle(false);
            return;
        }

        final String query =
                "SELECT count(w.id) AS number FROM " + conf.getSchema() + conf.getTable() + " AS w "+
                "WHERE w.id IN " + Sql.listPrepared(wordIds.toArray()) + " AND w.owner = ?";
        final JsonArray values = new JsonArray(wordIds).addString(user.getUserId());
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
