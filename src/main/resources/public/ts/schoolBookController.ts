import { notify, idiom as lang, template, routes, model, ng } from 'entcore/entcore';
import { schoolBook } from './model';
import { moment } from 'entcore/libs/moment/moment';
import { _ } from 'entcore/libs/underscore/underscore';

export let schoolBookController = ng.controller('SchoolBookController', [
	'$scope', 'route', 'model',
	function ($scope, route, model) {

		route({
			defaultView: function () {
				//template.open('main', 'oneTemplate');
			}
		})
	}
]);

