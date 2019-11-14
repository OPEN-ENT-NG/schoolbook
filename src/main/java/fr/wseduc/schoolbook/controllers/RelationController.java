package fr.wseduc.schoolbook.controllers;

import fr.wseduc.rs.Post;
import fr.wseduc.rs.Put;
import fr.wseduc.schoolbook.SchoolBook;
import fr.wseduc.schoolbook.filters.AcknowledgeOwnerFilter;
import fr.wseduc.schoolbook.filters.ReplyFilter;
import fr.wseduc.schoolbook.service.AcknowledgeService;
import fr.wseduc.schoolbook.service.ResponseService;
import fr.wseduc.schoolbook.service.impl.AcknowledgeServiceImpl;
import fr.wseduc.schoolbook.service.impl.ResponseServiceImpl;
import fr.wseduc.security.ActionType;
import fr.wseduc.security.SecuredAction;
import fr.wseduc.webutils.Either;
import fr.wseduc.webutils.http.Renders;
import org.entcore.common.controller.ControllerHelper;
import org.entcore.common.http.filter.ResourceFilter;
import org.entcore.common.http.filter.sql.OwnerOnly;
import org.entcore.common.notification.NotificationUtils;
import org.entcore.common.service.impl.SqlCrudService;
import org.entcore.common.user.UserInfos;
import org.vertx.java.core.http.RouteMatcher;

import io.vertx.core.Handler;
import io.vertx.core.Vertx;
import io.vertx.core.http.HttpServerRequest;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static fr.wseduc.webutils.request.RequestUtils.bodyToJson;
import static org.entcore.common.user.UserUtils.getUserInfos;

public class RelationController extends ControllerHelper {
	private final ResponseService responseService;
	private AcknowledgeService acknowledgeService;
	private final SqlCrudService wordCrudService;
	private final Renders render;

	private enum NotificationType {
		RESPONSE, MODIFY_RESPONSE, ACKNOWLEDGE
	}

	@Override
	public void init(Vertx vertx, JsonObject config, RouteMatcher rm,
			Map<String, fr.wseduc.webutils.security.SecuredAction> securedActions) {
		super.init(vertx, config, rm, securedActions);
		this.acknowledgeService = new AcknowledgeServiceImpl(vertx.eventBus());
	}

	public RelationController() {
		this.responseService = new ResponseServiceImpl();

		this.wordCrudService = new SqlCrudService(SchoolBook.SCHEMA, SchoolBook.WORD_TABLE, null,
				new JsonArray().add("title").add("owner").add("text"), null);

		render = new Renders(vertx, config);
	}

	@Post("/relation/reply/:wordId")
	@SecuredAction(value = "", type = ActionType.RESOURCE)
	@ResourceFilter(ReplyFilter.class)
	public void replyWord(final HttpServerRequest request) {
		final String wordId = request.params().get("wordId");
		if (wordId == null || wordId.trim().isEmpty()) {
			badRequest(request);
			return;
		}
		getUserInfos(this.eb, request, new Handler<UserInfos>() {
			@Override
			public void handle(final UserInfos user) {
				if (user != null) {
					bodyToJson(request, new Handler<JsonObject>() {
						@Override
						public void handle(JsonObject content) {
							final String comment = content.getString("text");
							final String studentId = content.getString("studentId");
							if (comment == null || studentId == null || comment.trim().isEmpty()
									|| studentId.trim().isEmpty()) {
								badRequest(request);
								return;
							}

							wordCrudService.retrieve(wordId, new Handler<Either<String, JsonObject>>() {
								@Override
								public void handle(Either<String, JsonObject> event) {
									if (event.isRight()) {
										final JsonObject word = event.right().getValue();
										final String title = word.getString("title");
										final String owner = word.getString("owner");
										responseService.create(wordId, user, studentId, comment,
												new Handler<Either<String, JsonObject>>() {
													@Override
													public void handle(Either<String, JsonObject> event) {
														if (event.isRight()) {
															sendNotification(request, NotificationType.RESPONSE, user,
																	owner, title, wordId);

															Renders.renderJson(request, event.right().getValue());
														} else {
															JsonObject error = new JsonObject().put("error",
																	event.left().getValue());
															Renders.renderJson(request, error, 400);
														}
													}
												});
									} else {
										Renders.renderError(request);
									}
								}
							});
						}
					});
				} else {
					unauthorized(request);
				}
			}
		});
	}

	@Put("/relation/reply/:wordId/:id")
	@SecuredAction(value = "", type = ActionType.RESOURCE)
	@ResourceFilter(OwnerOnly.class)
	public void updateReplyWord(final HttpServerRequest request) {
		final String responseId = request.params().get("id");
		final String wordId = request.params().get("wordId");

		if (responseId == null || responseId.trim().isEmpty() || wordId == null || wordId.trim().isEmpty()) {
			badRequest(request);
			return;
		}

		getUserInfos(this.eb, request, new Handler<UserInfos>() {
			@Override
			public void handle(final UserInfos user) {
				if (user != null) {
					bodyToJson(request, new Handler<JsonObject>() {
						@Override
						public void handle(JsonObject content) {
							final String comment = content.getString("text");
							if (comment == null || comment.trim().isEmpty()) {
								badRequest(request);
								return;
							}

							wordCrudService.retrieve(wordId, new Handler<Either<String, JsonObject>>() {
								@Override
								public void handle(Either<String, JsonObject> event) {
									if (event.isRight()) {
										final JsonObject word = event.right().getValue();
										final String title = word.getString("title");
										final String owner = word.getString("owner");
										responseService.update(responseId, comment,
												new Handler<Either<String, JsonObject>>() {
													@Override
													public void handle(Either<String, JsonObject> event) {
														if (event.isRight()) {
															sendNotification(request, NotificationType.MODIFY_RESPONSE,
																	user, owner, title, wordId);

															Renders.renderJson(request, event.right().getValue());
														} else {
															JsonObject error = new JsonObject().put("error",
																	event.left().getValue());
															Renders.renderJson(request, error, 400);
														}
													}
												});
									} else {
										Renders.renderError(request);
									}
								}
							});
						}
					});
				} else {
					unauthorized(request);
				}

			}
		});
	}

	@Post("/relation/acknowledge/:wordId/:studentId")
	@SecuredAction(value = "", type = ActionType.RESOURCE)
	@ResourceFilter(AcknowledgeOwnerFilter.class)
	public void acknowledgeWord(final HttpServerRequest request) {
		final String wordId = request.params().get("wordId");
		final String studentId = request.params().get("studentId");

		if (wordId == null || studentId == null || wordId.trim().isEmpty() || studentId.trim().isEmpty()) {
			badRequest(request);
			return;
		}

		getUserInfos(this.eb, request, new Handler<UserInfos>() {
			@Override
			public void handle(final UserInfos user) {
				if (user != null) {
					wordCrudService.retrieve(wordId, new Handler<Either<String, JsonObject>>() {
						@Override
						public void handle(Either<String, JsonObject> event) {
							if (event.isRight()) {
								final JsonObject word = event.right().getValue();
								final String title = word.getString("title");
								final String owner = word.getString("owner");
								acknowledgeService.create(wordId, user, studentId,
										new Handler<Either<String, JsonObject>>() {
											@Override
											public void handle(Either<String, JsonObject> event) {
												if (event.isRight()) {
													sendNotification(request, NotificationType.ACKNOWLEDGE, user, owner,
															title, wordId);
													Renders.renderJson(request, event.right().getValue());
												} else {
													JsonObject error = new JsonObject().put("error",
															event.left().getValue());
													Renders.renderJson(request, error, 400);
												}
											}
										});
							} else {
								Renders.renderError(request);
							}
						}
					});

				} else {
					unauthorized(request);
				}

			}
		});
	}

	private void sendNotification(final HttpServerRequest request, final NotificationType notificationType,
			final UserInfos user, final String recipient, final String wordTitle, final String resourceId) {
		shareService.findUserIdsForShare(resourceId, user.getUserId(), resIds->{
		    if(resIds.succeeded()){
		        final Set<String> recipients = resIds.result();
                recipients.add(recipient);

                wordCrudService.retrieve(resourceId, event -> {
                    String notificationName;

                    final JsonObject params = new JsonObject();
                    JsonObject preview = null;

                    if (event.isRight()) {
                        final JsonObject word = event.right().getValue();
                        final JsonObject prev = NotificationUtils.htmlContentToPreview(word.getString("text"));
                        preview = prev;
                    } else {
                        Renders.renderError(request);
                    }

                    if (NotificationType.RESPONSE.equals(notificationType)
                            || NotificationType.MODIFY_RESPONSE.equals(notificationType)) {
                        notificationName = (NotificationType.RESPONSE.equals(notificationType)) ? "response" : "modifyResponse";
                        params.put("resourceUri", "/schoolbook#/report/" + resourceId);
                    } else {
                        notificationName = "acknowledge";
                        params.put("resourceUri", "/schoolbook#/word/" + resourceId);
                        // acknowledge notifcations are restricted as "INTERNAL", don't send push-notifs
                        //params.put("pushNotif", new JsonObject().put("title", "pushnotif.schoolbook.acknowledge").put("body",
                        //        user.getUsername() + " : " + wordTitle));
                    }

                    params.put("wordTitle", wordTitle);
                    params.put("uri", "/userbook/annuaire#" + user.getUserId() + "#" + user.getType());
                    params.put("username", user.getUsername());

                    RelationController.this.notification.notifyTimeline(
                            request, "schoolbook." + notificationName,
                            user, new ArrayList<>(recipients),
                            resourceId, null,
                            params, false, notificationName == "acknowledge" ? preview : null
                    );
                });
            }
        });
	}

}
