package fr.wseduc.schoolbook.utils;

import fr.wseduc.webutils.I18n;
import org.entcore.common.user.UserUtils;
import io.vertx.core.Handler;
import io.vertx.core.eventbus.EventBus;
import io.vertx.core.http.HttpServerRequest;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;

import static org.entcore.common.user.UserUtils.*;

public final class StudentUtils {

	private static String profile = "Student";

	private StudentUtils() {

	}

	public static void findRelative(final EventBus eb, final String userId, final JsonArray studentIds, Handler<JsonArray> handler) {
		final String customReturn =
				"MATCH (m:User)<-[:RELATED]-(visibles) WHERE visibles.id IN {studentIds} RETURN distinct m.id as id";
		final JsonObject params = new JsonObject().put("studentIds", studentIds);
		findVisibleUsers(eb, userId, false, customReturn, params, handler);
	}

	public static void findRelativeOfStudent(final EventBus eb, final String userId, final JsonArray studentIds, Handler<JsonArray> handler) {
		final String customReturn =
				"MATCH (m:User)<-[:RELATED]-(visibles) WHERE visibles.id IN {studentIds} RETURN distinct visibles.id as id, visibles.displayName as username, COLLECT(distinct {id: m.id, username: m.displayName}) as relatives";
		final JsonObject params = new JsonObject().put("studentIds", studentIds);
		findVisibleUsers(eb, userId, false, customReturn, params, handler);
	}

	public static void findVisibleStudentGroupAndUser(final EventBus eb, final HttpServerRequest request, final String userId, final Handler<JsonObject> handler) {
		final String customVisibleGroup = "WHERE profile.name = {profileName} RETURN distinct profileGroup.id as id, profileGroup.name as name, profileGroup.groupDisplayName as groupDisplayName, profileGroup.structureName as structureName";
		final JsonObject equalsProfilParam = new JsonObject().put("profileName", profile);

		final String acceptLanguage = I18n.acceptLanguage(request);

		findVisibleProfilsGroups(eb, userId, customVisibleGroup, equalsProfilParam, new Handler<JsonArray>() {
			@Override
			public void handle(JsonArray visibleGroups) {
				final JsonArray groups = new JsonArray();

				addResultInacceptLanguage(visibleGroups, acceptLanguage, groups);

				final String customVisibleManualGroup = "MATCH manualGroup-[:COMMUNIQUE*0..1]->(s:User {profiles : {profiles}}) RETURN distinct manualGroup.id as id, manualGroup.name as name, manualGroup.groupDisplayName as groupDisplayName, manualGroup.structureName as structureName";
				final JsonObject inProfileParam = new JsonObject().put("profiles", new JsonArray().add(profile));

				findVisibleManualGroups(eb, request, customVisibleManualGroup, inProfileParam, new Handler<JsonArray>() {
					@Override
					public void handle(JsonArray visibleManualGroups) {
						addResultInacceptLanguage(visibleManualGroups, acceptLanguage, groups);

						final String customUser = "WHERE profile.name = {profileName} RETURN distinct visibles.id as id, visibles.displayName as username, HEAD(visibles.profiles) as profile";

						findVisibleUsers(eb, userId, true, customUser, equalsProfilParam, new Handler<JsonArray>() {
							@Override
							public void handle(JsonArray visibleUsers) {
								JsonObject visibles = new JsonObject()
										.put("groups", groups)
										.put("users", visibleUsers);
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