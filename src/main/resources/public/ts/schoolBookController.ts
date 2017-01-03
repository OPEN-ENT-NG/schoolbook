import { notify, idiom as lang, template, routes, model, ng } from 'entcore/entcore';
import { schoolBook, Word, VisibleGroupUser } from './model';
import { $ } from "entcore/libs/jquery/jquery";
import { moment } from 'entcore/libs/moment/moment';
import { _ } from 'entcore/libs/underscore/underscore';

export let schoolBookController = ng.controller('SchoolBookController', [
	'$scope', 'route', 'model',
	function ($scope, route, model) {

		$scope.words = schoolBook.words;
		$scope.word = {};
		$scope.step;
        $scope.visibleGroupUser;
        $scope.selectedUsers = [];
        $scope.selectedGroups = [];

		route({
			defaultView: function () {
				template.open('main', 'word-list');
			}
		})

		$scope.newWord = function(){
			console.log($scope.words);
		console.log(schoolBook.words);
            $scope.visibleGroupUser = new VisibleGroupUser();
			$scope.step=1;
			template.open('main', 'new-word');
		}

		$scope.saveNewWord = function(word){
			console.log("words " + word);
			word.userList = cleanGroupOrUser($scope.selectedUsers);
            word.groupList = cleanGroupOrUser($scope.selectedGroups);

			new Word(word).save().then(function (ok) {
                if (ok) {
                    schoolBook.sync();
                    template.open('main', 'word-list');
                }
            });
		}

        var cleanGroupOrUser = function(list) {
            _.forEach(list, function(item) {
                delete item.type;
            });
            return list;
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


        $scope.selectGroupOrUserItem = function (selectedItem) {
            if (selectedItem.type == 'group') {
                $scope.selectedGroups.push(selectedItem);
            } else {
                $scope.selectedUsers.push(selectedItem);
            }
        };

        $scope.removeGroupOrUserItem = function (selectedItem) {
            if (selectedItem.groupOrUser == 'group') {
                var index = $scope.selectedGroups.indexOf(selectedItem);
                if (index !== -1) {
                    $scope.selectedGroups.splice(index, 1);
                }
            } else {
                var index = $scope.selectedUsers.indexOf(selectedItem);
                if (index !== -1) {
                    $scope.selectedUsers.splice(index, 1);
                }
            }
        };
	}
]);

