from django.urls import path
from .views import evaluate_job

urlpatterns = [
    path('evaluate-job/', evaluate_job, name='evaluate_job'),
]
