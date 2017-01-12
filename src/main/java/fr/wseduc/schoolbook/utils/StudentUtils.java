package fr.wseduc.schoolbook.utils;

import fr.wseduc.webutils.I18n;
import org.entcore.common.user.UserUtils;
import org.vertx.java.core.Handler;
import org.vertx.java.core.eventbus.EventBus;
import org.vertx.java.core.http.HttpServerRequest;
import org.vertx.java.core.json.JsonArray;
import org.vertx.java.core.json.JsonObject;

import static org.entcore.common.user.UserUtils.*;

public final class StudentUtils {

	private static String profile = "Student";

	private StudentUtils() {

	}

	public static void findRelative(final EventBus eb, final String userId, final JsonArray studentIds, Handler<JsonArray> handler) {
		final String customReturn =
				"MATCH (m:User)<-[:RELATED]-(visibles) WHERE visibles.id IN {studentIds} RETURN distinct m.id as id";
		final JsonObject params = new JsonObject().putArray("studentIds", studentIds);
		findVisibleUsers(eb, userId, false, customReturn, params, handler);
	}

	public static void findRelativeOfStudent(final EventBus eb, final String userId, final JsonArray studentIds, Handler<JsonArray> handler) {
		final String customReturn =
				"MATCH (m:User)<-[:RELATED]-(visibles) WHERE visibles.id IN {studentIds} RETURN distinct visibles.id as id, visibles.displayName as username, COLLECT(distinct {id: m.id, username: m.displayName}) as relatives";
		final JsonObject params = new JsonObject().putArray("studentIds", studentIds);
		findVisibleUsers(eb, userId, false, customReturn, params, handler);
	}

	public static void findStudentMembers(final EventBus eb, final String userId, final JsonArray groupIds, Handler<JsonArray> handler) {
		final String customReturn =
				"WHERE profile.name = {profileName} MATCH (s:Group)<-[:IN]-(visibles) " +
						"WHERE s.id IN {groupIds} " +
						"RETURN DISTINCT visibles.id as id, visibles.displayName as name ";
		final JsonObject params = new JsonObject().putString("profileName", profile).putArray("groupIds", groupIds);
		findVisibleUsers(eb, userId, true, customReturn, params, handler);
	}

	public static void countStudentMembers(final EventBus eb, final String userId, final JsonArray groupIds, final JsonArray userIds, final Handler<Long> handler) {
		if (groupIds != null && groupIds.size() > 0) {
			String whereQuery = "WHERE s.id IN {groupIds}";
			final JsonObject params = new JsonObject().putString("profileName", profile).putArray("groupIds", groupIds);

			final int countUserId;

			if (userIds != null && userIds.size() > 0) {
				whereQuery += " AND NOT(visibles.id IN {userIds})";
				params.putArray("userIds", userIds);
				countUserId = userIds.size();
			} else {
				countUserId = 0;
			}
			final String customReturn =
					"WHERE profile.name = {profileName} MATCH (s:Group)<-[:IN]-(visibles) " +
							whereQuery +
							"RETURN DISTINCT count(visibles) as countUser ";

			findVisibleUsers(eb, userId, true, customReturn, params, new Handler<JsonArray>() {
				@Override
				public void handle(JsonArray event) {
					Long result = 0L;
					if (event.size() == 1) {
						result = countUserId + event.<JsonObject>get(0).getLong("countUser");
					}

					handler.handle(result);
				}
			});
		} else {
			handler.handle(0L);
		}
	}

	public static void findVisibleStudentGroupAndUser(final EventBus eb, final HttpServerRequest request, final String userId, final Handler<JsonObject> handler) {
		final String customVisibleGroup = "WHERE profile.name = {profileName} RETURN distinct profileGroup.id as id, profileGroup.name as name, profileGroup.groupDisplayName as groupDisplayName";
		final JsonObject equalsProfilParam = new JsonObject().putString("profileName", profile);

		final String acceptLanguage = I18n.acceptLanguage(request);

		findVisibleProfilsGroups(eb, userId, customVisibleGroup, equalsProfilParam, new Handler<JsonArray>() {
			@Override
			public void handle(JsonArray visibleGroups) {
				final JsonArray groups = new JsonArray();

				addResultInacceptLanguage(visibleGroups, acceptLanguage, groups);

				final String customVisibleManualGroup = "MATCH l-[:COMMUNIQUE*0..1]->(s:User {profiles : {profiles}}) RETURN distinct manualGroup.id as id, manualGroup.name as name, manualGroup.groupDisplayName as groupDisplayName";
				final JsonObject inProfileParam = new JsonObject().putArray("profiles", new JsonArray().addString(profile));

				findVisibleManualGroups(eb, request, customVisibleManualGroup, inProfileParam, new Handler<JsonArray>() {
					@Override
					public void handle(JsonArray visibleManualGroups) {
						addResultInacceptLanguage(visibleManualGroups, acceptLanguage, groups);

						final String customUser = "WHERE profile.name = {profileName} RETURN distinct visibles.id as id, visibles.displayName as username";

						findVisibleUsers(eb, userId, true, customUser, equalsProfilParam, new Handler<JsonArray>() {
							@Override
							public void handle(JsonArray visibleUsers) {
								JsonObject visibles = new JsonObject()
										.putArray("groups", groups)
										.putArray("users", visibleUsers);
								handler.handle(visibles);
							}
						});
					}
				});

			}
		});
	}

	private static void addResultInacceptLanguage(JsonArray visibleGroups, String acceptLanguage, JsonArray groups) {
		for (Object u : visibleGroups) {
			if (!(u instanceof JsonObject)) continue;
			JsonObject group = (JsonObject) u;
			UserUtils.groupDisplayName(group, acceptLanguage);
			groups.add(group);
		}
	}

}