from rest_framework.decorators import api_view
from rest_framework.response import Response
import re

@api_view(['POST'])
def evaluate_job(request):
    """
    Evaluates if a job matches the user's profile based on scraped text.
    Expected Payload:
    {
        "job_text": "Full job description scraped from screen",
        "tech_stack": "React, Node, Python",
        "experience": "3",
        "resume_overview": "I am a full stack developer..."
    }
    """
    data = request.data
    job_text = data.get('job_text', '').lower()
    tech_stack = data.get('tech_stack', '')
    experience = data.get('experience', '')
    
    if not job_text:
        return Response({"apply": False, "reason": "No job text provided."})

    # AI / Heuristic Logic:
    # 1. Tech Stack Matching (Score-based)
    techs = [t.strip().lower() for t in tech_stack.split(',') if t.strip()]
    matched_techs = 0
    for tech in techs:
        # Simple word boundary regex to find exact tech mentions
        if re.search(rf'\b{re.escape(tech)}\b', job_text):
            matched_techs += 1
            
    tech_score = (matched_techs / len(techs)) if techs else 1.0

    # 2. Experience Matching (Basic extraction heuristic)
    # E.g., looking for "2-4 years" or "3+ yrs"
    exp_match = True
    if experience.isdigit():
        target_exp = int(experience)
        # Attempt to find years mentioned
        matches = re.findall(r'(\d+)\s*(?:-|to)\s*(\d+)\s*(?:years|yrs)', job_text)
        for match in matches:
            min_exp, max_exp = int(match[0]), int(match[1])
            if target_exp < min_exp or target_exp > max_exp:
                exp_match = False
                break

    # Decision logic: require at least 50% tech match and valid experience
    should_apply = tech_score >= 0.5 and exp_match
    
    reason = f"Tech Match: {tech_score*100:.0f}%. Experience Match: {exp_match}."

    return Response({
        "apply": should_apply,
        "reason": reason,
        "metrics": {
            "tech_score": tech_score,
            "matched_count": matched_techs,
            "total_techs": len(techs)
        }
    })
