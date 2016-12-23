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
import fr.wseduc.rs.Get;
import fr.wseduc.schoolbook.SchoolBook;
import fr.wseduc.schoolbook.filters.WordOwnerFilter;
import fr.wseduc.schoolbook.service.SchoolBookService;
import fr.wseduc.schoolbook.service.impl.SqlSchoolBookService;
import fr.wseduc.security.ActionType;
import fr.wseduc.security.SecuredAction;
import org.entcore.common.controller.ControllerHelper;
import org.entcore.common.events.EventStore;
import org.entcore.common.events.EventStoreFactory;
import org.entcore.common.http.filter.ResourceFilter;
import org.entcore.common.user.UserInfos;
import org.vertx.java.core.Handler;
import org.vertx.java.core.Vertx;
import org.vertx.java.core.http.HttpServerRequest;
import org.vertx.java.core.http.RouteMatcher;
import org.vertx.java.platform.Container;

import java.util.List;
import java.util.Map;

import static org.entcore.common.http.response.DefaultResponseHandler.defaultResponseHandler;
import static org.entcore.common.user.UserUtils.getUserInfos;

public class SchoolBookController extends ControllerHelper {

	private EventStore eventStore;
	private enum PagesEvent { ACCESS }

	private SchoolBookService schoolBookService;


	@Override
	public void init(Vertx vertx, Container container, RouteMatcher rm,
					 Map<String, fr.wseduc.webutils.security.SecuredAction> securedActions) {
		super.init(vertx, container, rm, securedActions);
		this.eventStore = EventStoreFactory.getFactory().getEventStore(SchoolBook.class.getSimpleName());
		this.schoolBookService = new SqlSchoolBookService(this.vertx, this.container.config().getString("db-schema", "schoolbook"));
	}

	public SchoolBookController() {

	}

	@Get("")
	@ApiDoc("Get page view")
	@SecuredAction("schoolbook.view")
	public void view(HttpServerRequest request) {
		renderView(request);
		eventStore.createAndStoreEvent(PagesEvent.ACCESS.name(), request);
	}

	@Delete("delete")
	@SecuredAction(value = "", type = ActionType.RESOURCE)
	@ResourceFilter(WordOwnerFilter.class)
	public void deleteWord(HttpServerRequest request){
		final List<String> ids = request.params().getAll("id");
		if(ids == null || ids.isEmpty()){
			badRequest(request);
			return;
		}
		getUserInfos(this.eb, request, new Handler<UserInfos>() {
			@Override
			public void handle(UserInfos user) {
				if(user != null){
					schoolBookService.deleteWord(ids, user, defaultResponseHandler(request));
				}else{
					unauthorized(request);
				}
			}
		});
	}
}
