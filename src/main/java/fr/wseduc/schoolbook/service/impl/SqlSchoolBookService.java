package fr.wseduc.schoolbook.service.impl;

import fr.wseduc.schoolbook.service.SchoolBookService;
import fr.wseduc.webutils.Either;
import fr.wseduc.webutils.Server;
import org.entcore.common.sql.Sql;
import org.entcore.common.sql.SqlResult;
import org.entcore.common.sql.SqlStatementsBuilder;
import org.entcore.common.user.UserInfos;
import org.vertx.java.core.Handler;
import org.vertx.java.core.Vertx;
import org.vertx.java.core.eventbus.EventBus;
import org.vertx.java.core.json.JsonArray;
import org.vertx.java.core.json.JsonObject;

import java.util.List;

public class SqlSchoolBookService implements SchoolBookService{

    private final EventBus eb;
    private final Sql sql;

    private final String usersTable;
    private final String wordTable;
    private final String responseTable;
    private final String acknowledgmentTable;
    private final String wordUserRecipientTable;

    public SqlSchoolBookService(Vertx vertx, String schema){
        this.eb = Server.getEventBus(vertx);
        this.sql = Sql.getInstance();
        this.usersTable = schema + ".users";
        this.wordTable = schema + ".word";
        this.responseTable = schema + ".response";
        this.acknowledgmentTable =schema + ".acknowledgment";
        this.wordUserRecipientTable = schema + "word_user_recipient";
    }

    @Override
    public void deleteWord(List<String> wordIds, UserInfos user, Handler<Either<String, JsonObject>> result) {
        SqlStatementsBuilder builder = new SqlStatementsBuilder();

        JsonArray values = new JsonArray()
                .add(user.getUserId());

        String deleteUserWord =
                " DELETE FROM " + wordTable + " uw " + "WHERE uw.owner = ? AND uw.id = ? IN ";
        deleteUserWord += generateInVars(wordIds, values);
        builder.prepared(deleteUserWord, values);

        sql.transaction(builder.build(), SqlResult.validUniqueResultHandler(result));
    }

    private String generateInVars(List<String> list, JsonArray values){
        StringBuilder builder = new StringBuilder();
        builder.append("(");

        for(String item : list){
            builder.append("?,");
            values.add(item);
        }
        if(list.size() > 0)
            builder.deleteCharAt(builder.length() - 1);
        builder.append(")");

        return builder.toString();
    }
}
