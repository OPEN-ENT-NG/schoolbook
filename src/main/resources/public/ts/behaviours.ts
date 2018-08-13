import { Behaviours, http, model } from "entcore";

Behaviours.register('schoolbook', {
	rights: {
		resource: {
			correctWord: {
				right: "fr-wseduc-schoolbook-controllers-SchoolBookController|updateWord"
			},
			shareWord: {
				right: "fr-wseduc-schoolbook-controllers-SchoolBookController|shareResource"
			},
			printWord: {
				right: "fr-wseduc-schoolbook-controllers-SchoolBookController|print"
			},
			removeWord: {
				right: "fr-wseduc-schoolbook-controllers-SchoolBookController|deleteWord"
			},
			reportWord:{
				right: "fr-wseduc-schoolbook-controllers-SchoolBookController|wordReport"
			},
			resendWord:{
				right: "fr-wseduc-schoolbook-controllers-SchoolBookController|resend"
			}
		},
		workflow: {
		}
	},
	dependencies: {},
	resourceRights: function () { },
	loadResources: function (callback) {
		callback([]);
	}
});
console.log('schoolbook behaviours loaded');