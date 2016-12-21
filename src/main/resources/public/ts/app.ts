import { notify, idiom as lang, template, ui, http, routes, model, ng } from 'entcore/entcore';
import { moment } from 'entcore/libs/moment/moment';
import { schoolBook } from './model';
import { schoolBookController } from './schoolBookController';

ng.controllers.push(schoolBookController);

routes.define(function ($routeProvider) {
    $routeProvider
        .otherwise({
            action: 'defaultView'
        })
});