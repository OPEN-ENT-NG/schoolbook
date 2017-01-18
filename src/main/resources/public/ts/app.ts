import { notify, idiom as lang, template, ui, http, routes, model, ng } from 'entcore/entcore';
import { moment } from 'entcore/libs/moment/moment';
import { schoolBook } from './model';
import { schoolBookController } from './schoolBookController';


routes.define(function ($routeProvider) {
    $routeProvider
        .when('/report/:wordId', {
            action: 'viewReport'
        })
        .when('/list', {
            action: 'viewList'
        })
        .otherwise({
            redirectTo: '/list'
        })
});


ng.controllers.push(schoolBookController);
