declare var Behaviours: any;
declare var http: any;
declare var model: any;

var schoolbookResources = {}

console.log('schoolbook behaviours loaded');

Behaviours.register('schoolbook', {
	rights: {},
	dependencies: {},
	resource: function(resource){},
	resourceRights: function(){},
	loadResources: function(callback){
		callback([]);
	}
});