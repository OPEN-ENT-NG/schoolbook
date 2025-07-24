import { routes, model, ng, moment } from 'entcore';
import { OwnerWord } from './model';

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

        $scope.normalizeDateToUtc = function(date: string) {
            if(date.lastIndexOf('+') !== -1 || date.toLowerCase().lastIndexOf('z') !== -1) {
                return date;
            }
            return date + 'Z';
        };

		$scope.formatDate = function (date) {
			return moment($scope.normalizeDateToUtc(date)).local().format('DD-MM-YYYY');
		};
	}
	]);

