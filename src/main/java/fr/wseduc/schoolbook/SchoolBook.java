package fr.wseduc.schoolbook;

import fr.wseduc.schoolbook.controllers.SchoolBookController;
import fr.wseduc.schoolbook.controllers.StudentController;
import org.entcore.common.http.BaseServer;

public class SchoolBook extends BaseServer {

	@Override
	public void start() {
		super.start();

		addController(new SchoolBookController());
		addController(new StudentController());
	}

}
