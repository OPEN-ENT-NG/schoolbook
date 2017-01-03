package fr.wseduc.schoolbook;

import fr.wseduc.schoolbook.controllers.RelationController;
import fr.wseduc.schoolbook.controllers.WordController;
import fr.wseduc.schoolbook.controllers.StudentController;
import fr.wseduc.schoolbook.controllers.SchoolBookController;
import org.entcore.common.http.BaseServer;
import org.entcore.common.sql.SqlConf;
import org.entcore.common.sql.SqlConfs;

public class SchoolBook extends BaseServer {
	public final static String SCHEMA = "schoolbook";

	@Override
	public void start() {
		super.start();

		SqlConf wordConf = SqlConfs.createConf(WordController.class.getName());
		wordConf.setSchema(SCHEMA);
		wordConf.setTable("word");

		addController(new SchoolBookController());
		addController(new WordController());
		addController(new RelationController());
		addController(new StudentController());

	}

}
