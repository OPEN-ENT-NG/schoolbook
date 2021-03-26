package fr.wseduc.schoolbook.filters;

import fr.wseduc.schoolbook.SchoolBook;
import fr.wseduc.webutils.http.Binding;
import org.entcore.common.http.filter.ResourcesProvider;
import org.entcore.common.sql.Sql;
import org.entcore.common.sql.SqlConf;
import org.entcore.common.sql.SqlConfs;
import org.entcore.common.sql.SqlResult;
import org.entcore.common.user.UserInfos;
import io.vertx.core.Handler;
import io.vertx.core.eventbus.Message;
import io.vertx.core.http.HttpServerRequest;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;

import java.util.ArrayList;
import java.util.List;

public class ShareAndOwnerAndRecipientFilter implements ResourcesProvider {

	private Sql sql;
	private String schema;

	public ShareAndOwnerAndRecipientFilter() {
		this.sql = Sql.getInstance();
		this.schema = SchoolBook.SCHEMA  + ".";
	}

	@Override
	public void authorize(final HttpServerRequest request, Binding binding, UserInfos user,
						  final Handler<Boolean> handler) {
		SqlConf conf = SqlConfs.getConf(binding.getServiceMethod().substring(0, binding.getServiceMethod().indexOf('|')));
		String word_id = request.params().get(conf.getResourceIdLabel());
		if (word_id != null && !word_id.trim().isEmpty()) {
			request.pause();
			String sharedMethod = binding.getServiceMethod().replaceAll("\\.", "-");

			List<String> groupsAndUserIds = new ArrayList<>();
			groupsAndUserIds.add(user.getUserId());
			if (user.getGroupsIds() != null) {
				groupsAndUserIds.addAll(user.getGroupsIds());
			}

			List<String> recipients = new ArrayList<>();
			recipients.add(user.getUserId());
			if (user.getChildrenIds() != null) recipients.addAll(user.getChildrenIds());

			String query =
				"SELECT count(w.id) FROM " + schema + conf.getTable() + " AS w" +
					" LEFT JOIN " + schema + conf.getShareTable() + " AS sh ON w.id = sh.resource_id" +
					" INNER JOIN " + schema + "word_user_recipient AS wur ON (w.id=wur.word_id)" +
					" WHERE (" +
						"(sh.member_id IN " + Sql.listPrepared(groupsAndUserIds.toArray()) + " AND sh.action = ?)" +
						" OR w.owner = ?" +
						" OR wur.user_id IN" + Sql.listPrepared(recipients.toArray()) +
					") AND w.id = ? ";
			JsonArray values = new fr.wseduc.webutils.collections.JsonArray(groupsAndUserIds)
					.add(sharedMethod)
					.add(user.getUserId())
					.addAll(new fr.wseduc.webutils.collections.JsonArray(recipients))
					.add(Sql.parseId(word_id));
			Sql.getInstance().prepared(query, values, new Handler<Message<JsonObject>>() {
				@Override
				public void handle(Message<JsonObject> message) {
					request.resume();
					Long count = SqlResult.countResult(message);
					handler.handle(count != null && count > 0);
				}
			});
		} else {
			handler.handle(false);
		}
	}

}
