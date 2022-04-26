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

import static org.entcore.common.http.response.DefaultResponseHandler.defaultResponseHandler;
import static org.entcore.common.user.UserUtils.getUserInfos;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import fr.wseduc.schoolbook.filters.ShareAndOwnerAndRecipientFilter;
import org.entcore.common.controller.ControllerHelper;
import org.entcore.common.events.EventHelper;
import org.entcore.common.events.EventStore;
import org.entcore.common.events.EventStoreFactory;
import org.entcore.common.http.filter.ResourceFilter;
import org.entcore.common.http.filter.sql.ShareAndOwner;
import org.entcore.common.notification.NotificationUtils;
import org.entcore.common.service.impl.SqlCrudService;
import org.entcore.common.share.ShareInfosQuery;
import org.entcore.common.user.UserInfos;
import org.entcore.common.user.UserUtils;
import org.entcore.common.utils.StringUtils;
import org.vertx.java.core.http.RouteMatcher;

import fr.wseduc.rs.ApiDoc;
import fr.wseduc.rs.Delete;
import fr.wseduc.rs.Get;
import fr.wseduc.rs.Post;
import fr.wseduc.rs.Put;
import fr.wseduc.schoolbook.SchoolBook;
import fr.wseduc.schoolbook.filters.StudentVisibilityFilter;
import fr.wseduc.schoolbook.service.AcknowledgeService;
import fr.wseduc.schoolbook.service.WordFilters;
import fr.wseduc.schoolbook.service.WordService;
import fr.wseduc.schoolbook.service.impl.AcknowledgeServiceImpl;
import fr.wseduc.schoolbook.service.impl.WordServiceImpl;
import fr.wseduc.schoolbook.utils.StudentUtils;
import fr.wseduc.security.ActionType;
import fr.wseduc.security.SecuredAction;
import fr.wseduc.webutils.Either;
import fr.wseduc.webutils.I18n;
import fr.wseduc.webutils.http.Renders;
import fr.wseduc.webutils.http.response.DefaultResponseHandler;
import fr.wseduc.webutils.request.RequestUtils;
import io.vertx.core.Handler;
import io.vertx.core.Vertx;
import io.vertx.core.http.HttpServerRequest;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;

public class SchoolBookController extends ControllerHelper {
	static final String RESOURCE_NAME = "word";

	private EventHelper eventHelper;
	private int pagingSize;
	private final WordService wordService;
	private final SqlCrudService crudService;
	private AcknowledgeService acknowledgeService;

	@Override
	public void init(Vertx vertx, JsonObject config, RouteMatcher rm,
			Map<String, fr.wseduc.webutils.security.SecuredAction> securedActions) {
		super.init(vertx, config, rm, securedActions);
		this.acknowledgeService = new AcknowledgeServiceImpl(vertx.eventBus());
		final EventStore eventStore = EventStoreFactory.getFactory().getEventStore(SchoolBook.class.getSimpleName());
		this.eventHelper = new EventHelper(eventStore);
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
		eventHelper.onAccess(request);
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
							wordService.list(user, new WordFilters(param, pagingSize),
									DefaultResponseHandler.arrayResponseHandler(request));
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
					wordService.listWordByRecipient(studentId, page, pagingSize,
							DefaultResponseHandler.arrayResponseHandler(request));
				} else {
					log.debug("User not found in session.");
					unauthorized(request);
				}
			}
		});
	}

	@Get("/count/:studentId")
	@ApiDoc("Get list of word of student")
	@SecuredAction(value = "", type = ActionType.RESOURCE)
	@ResourceFilter(StudentVisibilityFilter.class)
	public void countUnreadByRecipient(final HttpServerRequest request) {
		final String studentId = request.params().get("studentId");
		UserUtils.getUserInfos(eb, request, user -> {
			if (user != null) {
				wordService.countUnreadByRecipient(user.getUserId(), studentId, DefaultResponseHandler.defaultResponseHandler(request));
			} else {
				log.debug("User not found in session.");
				unauthorized(request);
			}
		});
	}

	@Get("/report/:id")
	@ApiDoc("Get report for ack and responses of a word")
	@SecuredAction(value = "schoolbook.read", type = ActionType.RESOURCE)
	@ResourceFilter(ShareAndOwnerAndRecipientFilter.class)
	public void wordReport(final HttpServerRequest request) {
		final String wordId = request.params().get("id");

		UserUtils.getUserInfos(eb, request, new Handler<UserInfos>() {
			@Override
			public void handle(final UserInfos user) {
				if (user != null) {
					wordService.wordReportByUser(user, wordId, DefaultResponseHandler.defaultResponseHandler(request));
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
							final JsonArray usersSafe = new JsonArray();
							final Set<String> userIds = new HashSet<String>();
							safeUsersCollections(usersJa, usersSafe, userIds);

							word.put("globalUsers", usersSafe);
							publishAndNotifies(word, user, new ArrayList<String>(userIds), request);
						}
					});
				} else {
					log.debug("User not found in session.");
					unauthorized(request);
				}
			}
		});
	}

	@Put("/word/:id")
	@ApiDoc("Update word")
	@SecuredAction(value = "schoolbook.contrib", type = ActionType.RESOURCE)
	@ResourceFilter(ShareAndOwner.class)
	public void updateWord(final HttpServerRequest request) {
		final String id = request.params().get("id");

		getUserInfos(this.eb, request, new Handler<UserInfos>() {
			@Override
			public void handle(UserInfos user) {
				if (user != null) {
					RequestUtils.bodyToJson(request, pathPrefix + "updateWord", new Handler<JsonObject>() {
						@Override
						public void handle(final JsonObject word) {
							crudService.update(id, word, defaultResponseHandler(request));
						}
					});
				} else {
					unauthorized(request);
				}
			}
		});
	}

	private JsonObject prepareNotificationParams(String wordId, JsonObject word, UserInfos user) {
		final String wordTitle = word.getString("title");
		JsonObject params = new JsonObject()//
				.put("username", user.getUsername())//
				.put("userUri", "/userbook/annuaire#" + user.getUserId() + "#" + user.getType())//
				.put("wordUri", String.format("/schoolbook#/word/%s", wordId))//
				.put("resourceUri", String.format("/schoolbook#/word/%s", wordId))//
				.put("wordTitle", wordTitle)//
				.put("pushNotif", new JsonObject().put("title", "schoolbook.push.notif.publish").put("body",
						user.getUsername() + " : " + wordTitle));
		params.put("preview", NotificationUtils.htmlContentToPreview(word.getString("text")));
		return params;
	}

	@Post("/word/resend/:id")
	@ApiDoc("Notify again recipient that has not read the word")
	@SecuredAction(value = "schoolbook.contrib", type = ActionType.RESOURCE)
	@ResourceFilter(ShareAndOwner.class)
	public void resend(final HttpServerRequest request) {
		final String id = request.params().get("id");
		if (StringUtils.isEmpty(id)) {
			badRequest(request);
			return;
		}
		getUserInfos(eb, request, user -> {
			if (user != null) {
				this.crudService.retrieve(id, resWord -> {
					if (resWord.isRight()) {
						JsonObject word = resWord.right().getValue();
						this.acknowledgeService.unacknowledgedUsersForWord(user, id, res -> {
							if (res.isRight() && res.right().getValue().size() > 0) {
								this.notification.notifyTimeline(request, "schoolbook.word-resend", user,
										res.right().getValue(), null, prepareNotificationParams(id, word, user));
								JsonObject result = new JsonObject().put("word_id", id).put("count",
										res.right().getValue().size());
								Renders.renderJson(request, result);
							} else if (res.right().getValue().size() == 0) {
								Renders.renderJson(request, new JsonObject().put("word_id", id).put("count", 0));
							} else {
								JsonObject error = new JsonObject().put("error", res.left().getValue());
								Renders.renderJson(request, error, 400);
							}
						});
					} else {
						notFound(request);
					}
				});
			} else {
				unauthorized(request);
			}
		});
	}

	@Get("/word/share/json/:id")
	@ApiDoc("Share word by id.")
	@ResourceFilter(ShareAndOwner.class)
	@SecuredAction(value = "schoolbook.manager", type = ActionType.RESOURCE)
	public void shareThread(final HttpServerRequest request) {
		final String id = request.params().get("id");
		if (StringUtils.isEmpty(id)) {
			badRequest(request);
			return;
		}
		getUserInfos(eb, request, user -> {
			if (user != null) {
				String search = request.params().get("search");
				ShareInfosQuery query = new ShareInfosQuery(search);
				// filter users
				query.getOnlyUsersWithProfiles().add(ShareInfosQuery.USER_PROFILE_TEACHER);
				query.getOnlyUsersWithProfiles().add(ShareInfosQuery.USER_PROFILE_PERSONNEL);
				query.getOnlyUsersWithProfiles().add(ShareInfosQuery.USER_PROFILE_GUEST);
				// filter groups
				query.getOnlyGroupsWithFilters().add(ShareInfosQuery.GROUP_FILTER_TEACHER);
				query.getOnlyGroupsWithFilters().add(ShareInfosQuery.GROUP_FILTER_PERSONNEL);
				query.getOnlyGroupsWithFilters().add(ShareInfosQuery.GROUP_FILTER_ADMINLOCAL);
				query.getOnlyGroupsWithFilters().add(ShareInfosQuery.GROUP_FILTER_GUEST);
				shareService.shareInfos(user.getUserId(), id, I18n.acceptLanguage(request),query , event -> {
					final Handler<Either<String, JsonObject>> handler = defaultResponseHandler(request);
					if (event.isRight()) {
						JsonObject result = event.right().getValue();
						// DONT NED TO FILTER ACTIONS => ONLY 1 TYPE OF RESOURCE (word)
						handler.handle(new Either.Right<String, JsonObject>(result));
					} else {
						handler.handle(
								new Either.Left<String, JsonObject>("Error finding shared resource."));
					}
				});
			} else {
				unauthorized(request);
			}
		});
	}

	@Put("/word/share/resource/:id")
	@ApiDoc("Share word by id.")
	@ResourceFilter(ShareAndOwner.class)
	@SecuredAction(value = "schoolbook.manager", type = ActionType.RESOURCE)
	public void shareResource(final HttpServerRequest request) {
		request.pause();
		UserUtils.getUserInfos(eb, request, user -> {
			if (user != null) {
				final String id = request.params().get("id");
				if (StringUtils.isEmpty(id)) {
					badRequest(request, "invalid.id");
					return;
				}
				crudService.retrieve(id, res -> {
					if (res.isRight()) {
						JsonObject word = res.right().getValue();
						request.resume();
						// dont need to send notification already done by shareResource
						shareResource(request, "schoolbook.word-shared", false,
								prepareNotificationParams(id, word, user), "title");
					} else {
						notFound(request, "Cannot found word with id:" + id);
					}
				});
			} else {
				unauthorized(request);
			}
		});
	}

	private void safeUsersCollections(JsonArray usersParam, JsonArray usersSafe, Set<String> userIds) {
		for (int i = 0; i < usersParam.size(); i++) {
			if (!(usersParam.getJsonObject(i) instanceof JsonObject))
				continue;
			final JsonObject joUser = usersParam.<JsonObject>getJsonObject(i);
			final String currentUserId = joUser.getString("id");
			if (!userIds.contains(currentUserId)) {
				userIds.add(currentUserId);
				usersSafe.add(joUser);
			}
		}
	}

	private void publishAndNotifies(final JsonObject word, final UserInfos user, final List<String> userIds,
			final HttpServerRequest request) {
		if (userIds.size() > 0) {
			wordService.publish(word, user, new Handler<Either<String, JsonObject>>() {
				@Override
				public void handle(Either<String, JsonObject> event) {
					if (event.isRight()) {
						final String wordId = event.right().getValue().getLong("id").toString();
						StudentUtils.findRelative(eb, user.getUserId(), new JsonArray(new ArrayList(userIds)),
								new Handler<JsonArray>() {
									@Override
									public void handle(JsonArray relatives) {
										if (relatives != null && relatives.size() > 0) {
											final List<String> relativeRecipient = new ArrayList<String>();
											for (int i = 0; i < relatives.size(); i++) {
												if (!(relatives.getJsonObject(i) instanceof JsonObject))
													continue;
												relativeRecipient
														.add(relatives.<JsonObject>getJsonObject(i).getString("id"));
											}

											userIds.addAll(relativeRecipient);

											sendNotification(request, wordId, user, userIds, word.getString("title"), word.getString("text"));

											Renders.created(request);

										} else {
											log.warn("No relative found for notification when creating the word");
											sendNotification(request, wordId, user, userIds, word.getString("title"), word.getString("text"));
											Renders.created(request);
										}
										eventHelper.onCreateResource(request, RESOURCE_NAME);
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

	private void sendNotification(final HttpServerRequest request, final String resourceId, final UserInfos user,
			final List<String> recipientSet, final String wordTitle, final String text) {
		final JsonObject params = new JsonObject()
				.put("uri", "/userbook/annuaire#" + user.getUserId() + "#" + user.getType())
				.put("username", user.getUsername()).put("wordTitle", wordTitle)
				.put("resourceUri", "/schoolbook#/word/" + resourceId)
				.put("pushNotif", new JsonObject().put("title", "schoolbook.push.notif.publish").put("body",
						user.getUsername() + " : " + wordTitle));

		this.notification.notifyTimeline(request, "schoolbook.publish", user, recipientSet, null, null, params, false, NotificationUtils.htmlContentToPreview(text));
	}

	@Delete("/delete/:id")
	@SecuredAction(value = "schoolbook.manager", type = ActionType.RESOURCE)
	@ResourceFilter(ShareAndOwner.class)
	public void deleteWord(final HttpServerRequest request) {
		final String id = request.params().get("id");

		getUserInfos(this.eb, request, new Handler<UserInfos>() {
			@Override
			public void handle(UserInfos user) {
				if (user != null) {
					crudService.delete(id, defaultResponseHandler(request));
				} else {
					unauthorized(request);
				}
			}
		});
	}

	@Get("/print/:id")
	@SecuredAction(value = "schoolbook.read", type = ActionType.RESOURCE)
	@ResourceFilter(ShareAndOwner.class)
	public void print(final HttpServerRequest request) {
		renderView(request, null, "print.html", null);
	}

	@Get("/word/:id")
	@ApiDoc("Get a specific word")
	@SecuredAction(value = "schoolbook.read", type = ActionType.RESOURCE)
	@ResourceFilter(ShareAndOwner.class)
	public void getWord(final HttpServerRequest request) {
		final String wordId = request.params().get("id");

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
