package fr.wseduc.schoolbook.controllers;

import fr.wseduc.rs.Post;
import fr.wseduc.rs.Put;
import fr.wseduc.schoolbook.filters.AcknowledgeOwnerFilter;
import fr.wseduc.schoolbook.filters.ReplyFilter;
import fr.wseduc.schoolbook.service.AcknowledgeService;
import fr.wseduc.schoolbook.service.ResponseService;
import fr.wseduc.schoolbook.service.impl.AcknowledgeServiceImpl;
import fr.wseduc.schoolbook.service.impl.ResponseServiceImpl;
import fr.wseduc.security.ActionType;
import fr.wseduc.security.SecuredAction;
import fr.wseduc.webutils.http.BaseController;
import org.entcore.common.http.filter.ResourceFilter;
import org.entcore.common.user.UserInfos;
import org.vertx.java.core.Handler;
import org.vertx.java.core.http.HttpServerRequest;
import org.vertx.java.core.json.JsonObject;

import static fr.wseduc.webutils.request.RequestUtils.bodyToJson;
import static org.entcore.common.http.response.DefaultResponseHandler.defaultResponseHandler;
import static org.entcore.common.user.UserUtils.getUserInfos;

public class RelationController extends BaseController {
	private final ResponseService responseService;
	private final AcknowledgeService acknowledgeService;

	public RelationController() {
		this.responseService = new ResponseServiceImpl();
		this.acknowledgeService = new AcknowledgeServiceImpl();
	}

	@Post("/relation/reply/:id")
	@SecuredAction(value = "", type = ActionType.RESOURCE)
	@ResourceFilter(ReplyFilter.class)
	public void replyWord(final HttpServerRequest request){
		final String wordId = request.params().get("id");
		if(wordId == null || wordId.trim().isEmpty()){
			badRequest(request);
			return;
		}
		getUserInfos(this.eb, request, new Handler<UserInfos>() {
			@Override
			public void handle(final UserInfos user) {
				if(user != null){
					bodyToJson(request, new Handler<JsonObject>() {
						@Override
						public void handle(JsonObject content) {
							if(!content.containsField("text") || !content.containsField("studentId")){
								badRequest(request);
								return;
							}
							final String comment = content.getString("text");
							final String studentId = content.getString("studenId");
							if(comment == null || studentId == null || comment.trim().isEmpty() || studentId.trim().isEmpty()) {
								badRequest(request);
								return;
							}
							responseService.create(wordId, user, studentId, comment, defaultResponseHandler(request));
						}
					});
				}else{
					unauthorized(request);
				}
			}
		});
	}

	@Put("/relation/acknowledge/:wordId/:studentId")
	@SecuredAction(value = "", type = ActionType.RESOURCE)
	@ResourceFilter(AcknowledgeOwnerFilter.class)
	public void acknowledgeWord(final HttpServerRequest request){
		final String wordId = request.params().get("wordId");
		final String stundentId = request.params().get("studentId");

		if( wordId == null || stundentId == null || wordId.trim().isEmpty() || stundentId.trim().isEmpty()){
			badRequest(request);
			return;
		}
		getUserInfos(this.eb, request, new Handler<UserInfos>() {
			@Override
			public void handle(UserInfos user) {
				if(user != null){
					acknowledgeService.create(wordId, user, stundentId, defaultResponseHandler(request));
				}else{
					unauthorized(request);
				}

			}
		});
	}
}
