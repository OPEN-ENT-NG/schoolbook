/*
 * Copyright © WebServices pour l'Éducation, 2014
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package fr.wseduc.schoolbook.controllers;

import fr.wseduc.rs.ApiDoc;
import fr.wseduc.rs.Delete;
import fr.wseduc.rs.Post;
import fr.wseduc.schoolbook.filters.WordOwnerFilter;
import fr.wseduc.schoolbook.service.WordService;
import fr.wseduc.schoolbook.service.impl.WordServiceImpl;
import fr.wseduc.schoolbook.utils.StudentUtils;
import fr.wseduc.security.ActionType;
import fr.wseduc.security.SecuredAction;
import fr.wseduc.webutils.Either;
import fr.wseduc.webutils.http.Renders;
import fr.wseduc.webutils.request.RequestUtils;
import org.entcore.common.controller.ControllerHelper;
import org.entcore.common.http.filter.ResourceFilter;
import org.entcore.common.user.UserInfos;
import org.entcore.common.user.UserUtils;
import org.vertx.java.core.Handler;
import org.vertx.java.core.http.HttpServerRequest;
import org.vertx.java.core.json.JsonArray;
import org.vertx.java.core.json.JsonObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.entcore.common.http.response.DefaultResponseHandler.defaultResponseHandler;
import static org.entcore.common.user.UserUtils.getUserInfos;

public class WordController extends ControllerHelper {

	private final WordService wordService;

	public WordController() {
		this.wordService = new WordServiceImpl();
	}

	@Post("/word")
	@ApiDoc("Create word")
	@SecuredAction(value = "schoolbook.create")
	public void createWord(final HttpServerRequest request) {
		UserUtils.getUserInfos(eb, request, new Handler<UserInfos>() {
			@Override
			public void handle(final UserInfos user) {
				if (user != null) {
					RequestUtils.bodyToJson(request, pathPrefix + "createWord", new Handler<JsonObject>() {
						@Override
						public void handle(final JsonObject word) {

							final JsonArray usersJa = word.getArray("userList", new JsonArray());
							final JsonArray groupsJa = word.getArray("groupList", new JsonArray());

							if (groupsJa.size() > 0) {
								//find group member
								JsonArray groupIds = new JsonArray();
								for (int i = 0; i < groupsJa.size(); i++) {
									if (!(groupsJa.get(i) instanceof JsonObject)) continue;
									groupIds.addString(groupsJa.<JsonObject>get(i).getString("id"));
								}

								StudentUtils.findStudentMembers(eb, user.getUserId(), groupIds, new Handler<JsonArray>() {
											@Override
											public void handle(JsonArray membersJa) {
												if (membersJa != null) {
													//users list without duplicates
													final JsonArray usersSafe = new JsonArray();
													final Set<String> userIds = new HashSet<String>();

													//users
													safeUsersCollections(usersJa, usersSafe, userIds);

													//members of groups
													safeUsersCollections(membersJa, usersSafe, userIds);

													word.putArray("globalUsers", usersSafe);
													publishAndNotifies(word, user, userIds, request);

												} else {
													log.error("Failure to find group members : JsonArray null");
													renderError(request);
												}
											}
										}
								);
							} else {
								//only users
								final JsonArray usersSafe = new JsonArray();
								final Set<String> userIds = new HashSet<String>();
								safeUsersCollections(usersJa, usersSafe, userIds);

								word.putArray("globalUsers", usersSafe);
								publishAndNotifies(word, user, userIds, request);
							}
						}
					});
				} else {
					log.debug("User not found in session.");
					unauthorized(request);
				}
			}
		});
	}

	private void safeUsersCollections(JsonArray usersParam, JsonArray usersSafe, Set<String> userIds) {
		for (int i=0;i<usersParam.size();i++) {
			if (!(usersParam.get(i) instanceof JsonObject)) continue;
			final JsonObject joUser = usersParam.<JsonObject>get(i);
			final String currentUserId = joUser.getString("id");
			if (!userIds.contains(currentUserId)) {
				userIds.add(currentUserId);
				usersSafe.add(joUser);
			}
		}
	}

	private void publishAndNotifies(final JsonObject word, final UserInfos user, final Set<String> userIds, final HttpServerRequest request) {
		if (userIds.size() > 0) {
			wordService.publish(word, user, new Handler<Either<String, JsonObject>>() {
				@Override
				public void handle(Either<String, JsonObject> event) {
					if (event.isRight()) {
						StudentUtils.findRelative(eb, user.getUserId(), new JsonArray(new ArrayList(userIds)), new Handler<JsonArray>() {
							@Override
							public void handle(JsonArray relatives) {
								if (relatives != null && relatives.size() > 0) {
									final List<String> recipientSet = new ArrayList<String>();
									for (int i = 0; i < relatives.size(); i++) {
										if (!(relatives.get(i) instanceof JsonObject)) continue;
										recipientSet.add(relatives.<JsonObject>get(i).getString("id"));
									}
									// without ack only relative
									if (word.getBoolean("acknowledgment", false)) {
										//TODO
										// sendNotification();
									} else {
										//relative + student
										recipientSet.addAll(userIds);
										//TODO
										// sendNotification();
									}

									Renders.created(request);

								} else {
									log.warn("No relative found for notification when creating the word");
									Renders.created(request);
								}
							}
						});
					} else {
						renderError(request);
					}
				}
			});
		} else {
			badRequest(request, "schoolbook.create.empty.users");
		}
	}

	//TODO
	private void sendNotification(final HttpServerRequest request, final String notificationName,
	                              final UserInfos user, final List<String> recipientSet, final String relativeUri, final String wordTitle,
	                              final String idResource) {
		JsonObject params = new JsonObject();
		params.putString("uri", container.config().getString("host", "http://localhost:8090") +
				"/schoolbook#" + relativeUri);
		params.putString("userUri", container.config().getString("host", "http://localhost:8090") +
				"/userbook/annuaire#" + user.getUserId() + "#" + user.getType());
		params.putString("username", user.getUsername());
		params.putString("wordTitle", wordTitle);
		params.putString("resourceUri", params.getString("uri"));
		this.notification.notifyTimeline(request,"schoolbook." + notificationName, user, recipientSet, idResource, params);
	}


	@Delete("/word/delete")
	@SecuredAction(value = "", type = ActionType.RESOURCE)
	@ResourceFilter(WordOwnerFilter.class)
	public void deleteWord(final HttpServerRequest request) {
		final List<String> ids = request.params().getAll("id");
		if(ids == null || ids.isEmpty()){
			badRequest(request);
			return;
		}
		getUserInfos(this.eb, request, new Handler<UserInfos>() {
			@Override
			public void handle(UserInfos user) {
				if(user != null){
					wordService.delete(ids, defaultResponseHandler(request));
				}else{
					unauthorized(request);
				}
			}
		});
	}

}
