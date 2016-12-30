import { notify, idiom as lang, template, routes, model, ng } from 'entcore/entcore';
import { schoolBook, Word } from './model';
import { $ } from "entcore/libs/jquery/jquery";
import { moment } from 'entcore/libs/moment/moment';
import { _ } from 'entcore/libs/underscore/underscore';

export let schoolBookController = ng.controller('SchoolBookController', [
	'$scope', 'route', 'model',
	function ($scope, route, model) {

		$scope.words = schoolBook.words;
		$scope.word = {};
		$scope.step;

		route({
			defaultView: function () {
				template.open('main', 'word-list');
			}
		})

		$scope.newWord = function(){
			console.log($scope.words);
		console.log(schoolBook.words);
			$scope.step=1;
			template.open('main', 'new-word');
		}

		$scope.saveNewWord = function(word){
			console.log("words " + word);
			word.userList = [{"id" : "e4d5cd13-d44c-4bd8-8f8e-a3e8ad3d2ca5", "name" : "Ana CAVEL"}];
			new Word(word).save();
			notify.info('Le mot à bien été envoyé');
			template.open('main', 'word-list');
		}

		$scope.previousStep= function(){
			if($scope.step > 1)
				$scope.step--;
		}

		$scope.nextStep = function(){
			if($scope.step < 4)
				$scope.step++;
		}

		$scope.cancelNewWord = function(){
			template.open('main', 'word-list');
		}

		$scope.extractText = function(content){
        	return $("<span>"+content+"</span>").text();
    	};

    	$scope.formatDate = function(date){
			return moment(date).format('LLLL');
		};

		$scope.hasCreationRight = function(date){
			return model.me.profiles[0] === "Teacher";
		};

	}
]);

