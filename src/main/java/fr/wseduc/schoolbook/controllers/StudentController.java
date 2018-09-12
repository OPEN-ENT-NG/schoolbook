package fr.wseduc.schoolbook.controllers;

import fr.wseduc.rs.ApiDoc;
import fr.wseduc.rs.Get;
import fr.wseduc.rs.Post;
import fr.wseduc.schoolbook.utils.StudentUtils;
import fr.wseduc.security.ActionType;
import fr.wseduc.security.SecuredAction;
import fr.wseduc.webutils.http.BaseController;
import fr.wseduc.webutils.http.Renders;
import fr.wseduc.webutils.request.RequestUtils;
import org.entcore.common.user.UserInfos;
import org.entcore.common.user.UserUtils;
import io.vertx.core.Handler;
import io.vertx.core.http.HttpServerRequest;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;

public class StudentController extends BaseController {

	public StudentController() {}

	@Get("/students/visibles")
	@ApiDoc("Lists visible student groups or users for a given user.")
	@SecuredAction(value = "", type = ActionType.AUTHENTICATED)
	public void visiblesStudent(final HttpServerRequest request) {
		UserUtils.getUserInfos(eb, request, new Handler<UserInfos>() {
			@Override
			public void handle(final UserInfos user) {
				if (user != null) {
					StudentUtils.findVisibleStudentGroupAndUser(eb, request, user.getUserId(), new Handler<JsonObject>() {
						@Override
						public void handle(JsonObject event) {
							Renders.renderJson(request, event);
						}
					});
				}
				else {
					log.debug("User not found in session.");
					unauthorized(request);
				}

			}
		});
	}
}
