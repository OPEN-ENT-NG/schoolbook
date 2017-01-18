import { routes, model, ng } from 'entcore/entcore';
import { OwnerWord } from './model';
import { $ } from "entcore/libs/jquery/jquery";
import { _ } from 'entcore/libs/underscore/underscore';

export let printController = ng.controller('PrintController', [
	'$scope', 'route', 'model',
	function ($scope, route, model, ) {
		route({
			viewPrint: function(params){
				$scope.word = new OwnerWord({});
				$scope.array = [];

				for (var i=0; i<params.number; i++) {
					$scope.array.push(i);
				}
				console.log($scope.array);
				$scope.word.getWord(params.wordId).then((bool) => {
					if(true){
						$scope.$apply();
						setTimeout(function(){
							window.print();
						}, 1000);
					}
				})
			}
		})
	}
	]);

