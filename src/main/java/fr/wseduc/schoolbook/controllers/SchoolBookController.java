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

import fr.wseduc.rs.*;
import fr.wseduc.schoolbook.SchoolBook;
import fr.wseduc.schoolbook.filters.StudentVisibilityFilter;
import fr.wseduc.schoolbook.service.WordService;
import fr.wseduc.schoolbook.service.impl.WordServiceImpl;
import fr.wseduc.schoolbook.utils.StudentUtils;
import fr.wseduc.security.ActionType;
import fr.wseduc.security.SecuredAction;
import fr.wseduc.webutils.Either;
import fr.wseduc.webutils.http.Renders;
import fr.wseduc.webutils.http.response.DefaultResponseHandler;
import fr.wseduc.webutils.request.RequestUtils;
import org.entcore.common.controller.ControllerHelper;
import org.entcore.common.events.EventStore;
import org.entcore.common.events.EventStoreFactory;
import org.entcore.common.http.filter.ResourceFilter;
import org.entcore.common.http.filter.sql.OwnerOnly;
import org.entcore.common.service.impl.SqlCrudService;
import org.entcore.common.user.UserInfos;
import org.entcore.common.user.UserUtils;
import io.vertx.core.Handler;
import io.vertx.core.Vertx;
import io.vertx.core.http.HttpServerRequest;
import org.vertx.java.core.http.RouteMatcher;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;


import java.util.*;

import static org.entcore.common.http.response.DefaultResponseHandler.defaultResponseHandler;
import static org.entcore.common.user.UserUtils.getUserInfos;

public class SchoolBookController extends ControllerHelper {

	private EventStore eventStore;
	private enum PagesEvent { ACCESS };
	private int pagingSize;

	private final WordService wordService;
	private final SqlCrudService crudService;

	@Override
	public void init(Vertx vertx, JsonObject config, RouteMatcher rm,
					 Map<String, fr.wseduc.webutils.security.SecuredAction> securedActions) {
		super.init(vertx, config, rm, securedActions);
		eventStore = EventStoreFactory.getFactory().getEventStore(SchoolBook.class.getSimpleName());
	}

	public SchoolBookController(final int pagingSize) {
		this.wordService = new WordServiceImpl();
		this.crudService = new SqlCrudService(SchoolBook.SCHEMA, SchoolBook.WORD_TABLE);
		this.pagingSize = pagingSize;
	}

	@Get("")
	@ApiDoc("Get page view")
	@SecuredAction("schoolbook.view")
	public void view(HttpServerRequest request) {
		renderView(request);
		eventStore.createAndStoreEvent(PagesEvent.ACCESS.name(), request);
	}

	@Post("/list")
	@ApiDoc("Get list of word")
	@SecuredAction(value = "", type = ActionType.AUTHENTICATED)
	public void list(final HttpServerRequest request) {
		UserUtils.getUserInfos(eb, request, new Handler<UserInfos>() {
			@Override
			public void handle(final UserInfos user) {
				if (user != null) {
					RequestUtils.bodyToJson(request, pathPrefix + "listWord", new Handler<JsonObject>() {
						@Override
						public void handle(final JsonObject param) {
							final int page = param.getInteger("page", 0);
							wordService.list(user.getUserId(), page, pagingSize, DefaultResponseHandler.arrayResponseHandler(request));
						}
					});
				} else {
					log.debug("User not found in session.");
					unauthorized(request);
				}
			}
		});
	}

	@Get("/list/:page/:studentId")
	@ApiDoc("Get list of word of student")
	@SecuredAction(value = "", type = ActionType.RESOURCE)
	@ResourceFilter(StudentVisibilityFilter.class)
	public void listByRecipient(final HttpServerRequest request) {
		final String p = request.params().get("page");
		final Integer page = parseInt(p);

		if (page == null) {
			badRequest(request);
			return;
		}

		final String studentId = request.params().get("studentId");

		UserUtils.getUserInfos(eb, request, new Handler<UserInfos>() {
			@Override
			public void handle(final UserInfos user) {
				if (user != null) {
					wordService.listWordByRecipient(studentId, page, pagingSize, DefaultResponseHandler.arrayResponseHandler(request));
				} else {
					log.debug("User not found in session.");
					unauthorized(request);
				}
			}
		});
	}

	@Get("/report/:wordId")
	@ApiDoc("Get report for ack and responses of a word")
	@SecuredAction(value = "", type = ActionType.RESOURCE)
	@ResourceFilter(OwnerOnly.class)
	public void wordReport(final HttpServerRequest request) {
		final String wordId = request.params().get("wordId");

		UserUtils.getUserInfos(eb, request, new Handler<UserInfos>() {
			@Override
			public void handle(final UserInfos user) {
				if (user != null) {
					wordService.wordReport(wordId, DefaultResponseHandler.defaultResponseHandler(request));
				} else {
					log.debug("User not found in session.");
					unauthorized(request);
				}
			}
		});
	}

	private Integer parseInt(String number) {
		try {
			return Integer.valueOf(number);
		} catch (NumberFormatException e) {
			return null;
		}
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

							final JsonArray usersJa = word.getJsonArray("userList", new JsonArray());
							final JsonArray groupsJa = word.getJsonArray("groupList", new JsonArray());

							if (groupsJa.size() > 0) {
								//find group member
								JsonArray groupIds = new JsonArray();
								for (int i = 0; i < groupsJa.size(); i++) {
									if (!(groupsJa.getJsonObject(i) instanceof JsonObject)) continue;
									groupIds.add(groupsJa.<JsonObject>getJsonObject(i).getString("id"));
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

													word.put("globalUsers", usersSafe);
													publishAndNotifies(word, user, new ArrayList<String>(userIds), request);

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

								word.put("globalUsers", usersSafe);
								publishAndNotifies(word, user, new ArrayList<String>(userIds), request);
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

	@Put("/word/:wordId")
	@ApiDoc("Update word")
	@SecuredAction(value = "", type = ActionType.RESOURCE)
	@ResourceFilter(OwnerOnly.class)
	public void updateWord(final HttpServerRequest request) {
		final String id = request.params().get("wordId");

		getUserInfos(this.eb, request, new Handler<UserInfos>() {
			@Override
			public void handle(UserInfos user) {
				if(user != null){
					RequestUtils.bodyToJson(request, pathPrefix + "updateWord", new Handler<JsonObject>() {
						@Override
						public void handle(final JsonObject word) {
							crudService.update(id, word, defaultResponseHandler(request));
						}
					});
				}else{
					unauthorized(request);
				}
			}
		});
	}

	private void safeUsersCollections(JsonArray usersParam, JsonArray usersSafe, Set<String> userIds) {
		for (int i=0;i<usersParam.size();i++) {
			if (!(usersParam.getJsonObject(i) instanceof JsonObject)) continue;
			final JsonObject joUser = usersParam.<JsonObject>getJsonObject(i);
			final String currentUserId = joUser.getString("id");
			if (!userIds.contains(currentUserId)) {
				userIds.add(currentUserId);
				usersSafe.add(joUser);
			}
		}
	}

	private void publishAndNotifies(final JsonObject word, final UserInfos user, final List<String> userIds, final HttpServerRequest request) {
		if (userIds.size() > 0) {
			wordService.publish(word, user, new Handler<Either<String, JsonObject>>() {
				@Override
				public void handle(Either<String, JsonObject> event) {
					if (event.isRight()) {
						final String wordId = event.right().getValue().getLong("id").toString();
						StudentUtils.findRelative(eb, user.getUserId(), new JsonArray(new ArrayList(userIds)), new Handler<JsonArray>() {
							@Override
							public void handle(JsonArray relatives) {
								if (relatives != null && relatives.size() > 0) {
									final List<String> relativeRecipient = new ArrayList<String>();
									for (int i = 0; i < relatives.size(); i++) {
										if (!(relatives.getJsonObject(i) instanceof JsonObject)) continue;
										relativeRecipient.add(relatives.<JsonObject>getJsonObject(i).getString("id"));
									}

									userIds.addAll(relativeRecipient);

									sendNotification(request, wordId, user, userIds, word.getString("title"));

									Renders.created(request);

								} else {
									log.warn("No relative found for notification when creating the word");
									sendNotification(request, wordId, user, userIds, word.getString("title"));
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

	private void sendNotification(final HttpServerRequest request, final String resourceId,
	                              final UserInfos user, final List<String> recipientSet, final String wordTitle) {
		final JsonObject params = new JsonObject()
				.put("uri", "/userbook/annuaire#" + user.getUserId() + "#" + user.getType())
				.put("username", user.getUsername())
				.put("wordTitle", wordTitle)
				.put("resourceUri", "/schoolbook#/word/" + resourceId)
				.put("pushNotif", new JsonObject().put("title", "schoolbook.push.notif.publish").put("body", user.getUsername()+ " : "+ wordTitle));


		this.notification.notifyTimeline(request,"schoolbook.publish", user, recipientSet, null, params);
	}


	@Delete("/delete/:wordId")
	@SecuredAction(value = "", type = ActionType.RESOURCE)
	@ResourceFilter(OwnerOnly.class)
	public void deleteWord(final HttpServerRequest request) {
		final String id = request.params().get("wordId");

		getUserInfos(this.eb, request, new Handler<UserInfos>() {
			@Override
			public void handle(UserInfos user) {
				if(user != null){
					crudService.delete(id, defaultResponseHandler(request));
				}else{
					unauthorized(request);
				}
			}
		});
	}

	@Get("/print")
	@SecuredAction(value = "schoolbook.print", type = ActionType.AUTHENTICATED)
	public void print(final HttpServerRequest request) {
		renderView(request, null, "print.html", null);
	}

	@Get("/word/:wordId")
	@ApiDoc("Get a specific word")
	@SecuredAction(value = "", type = ActionType.RESOURCE)
	@ResourceFilter(OwnerOnly.class)
	public void getWord(final HttpServerRequest request) {
		final String wordId = request.params().get("wordId");

		UserUtils.getUserInfos(eb, request, new Handler<UserInfos>() {
			@Override
			public void handle(final UserInfos user) {
				if (user != null) {
					crudService.retrieve(wordId, DefaultResponseHandler.defaultResponseHandler(request));
				} else {
					log.debug("User not found in session.");
					unauthorized(request);
				}
			}
		});
	}
}
