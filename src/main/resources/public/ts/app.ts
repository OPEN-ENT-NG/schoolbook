import { routes, ng } from 'entcore';
import { schoolBookController } from './schoolBookController';
import { printController } from './printController';

routes.define(function ($routeProvider) {
    $routeProvider
        .when('/report/:wordId', {
            action: 'viewReport'
        })
        .when('/word/:wordId', {
            action: 'viewList'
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
