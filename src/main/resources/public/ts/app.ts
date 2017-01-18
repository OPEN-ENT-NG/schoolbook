import { routes, ng } from 'entcore/entcore';
import { schoolBookController } from './schoolBookController';
import { printController } from './printController';

routes.define(function ($routeProvider) {
    $routeProvider
        .when('/report/:wordId', {
            action: 'viewReport'
        })
        .when('/list', {
            action: 'viewList'
        })
        .when('/printWord/:wordId/:number', {
            action: 'viewPrint'
        })
        .otherwise({
            redirectTo: '/list'
        })
});


ng.controllers.push(schoolBookController);
ng.controllers.push(printController);
