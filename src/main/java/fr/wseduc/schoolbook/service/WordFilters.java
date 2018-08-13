package fr.wseduc.schoolbook.service;

import org.entcore.common.utils.StringUtils;

import io.vertx.core.json.JsonObject;

public class WordFilters {
	private final JsonObject params;
	private final int pageSize;

	public static enum WordFilter {
		Any, Owned, Shared
	}

	public WordFilters(JsonObject params, int pageSize) {
		super();
		this.params = params;
		this.pageSize = pageSize;
	}

	public int getPage() {
		return params.getInteger("page", 0);
	}

	public WordFilter getFilter() {
		String val = params.getString("filter", null);
		return StringUtils.isEmpty(val) ? WordFilter.Any : WordFilter.valueOf(val);
	}

	public int getPageSize() {
		return pageSize;
	}

}