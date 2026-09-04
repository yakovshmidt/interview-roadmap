
Hey hey,

We are happy that you are one step closer to your dream job! 🚀

Coding mock interviews are essential for refining your skills, building confidence, and creating a safe space to fail forward. Whether you're playing the interviewer or the interviewee, approaching mocks intentionally can elevate both sides of the process.

This article is designed to teach you how to act during mock interviews.

First and foremost, we are talking about **two-way coding mocks**, meaning you need to allocate 2 hours for the mock.

The 2 hours will be split into two parts:

1. When you act as the interviewer (you ask another fellow your well-prepared question).
2. When you act as the interviewee (you solve a problem prepared for you by another fellow).

## How to Act as an Interviewee

Since we are here to learn how to pass interviews, let’s first learn how to solve problems correctly in a FAANG style.

Let’s use the typical *Two Sum* problem as an example.

Let’s imagine your interviewer says:

> *"Given an array of integers `nums` and an integer `target`, return the indices of the two numbers such that they add up to `target`. You may assume that each input has exactly one solution, and you may not use the same element twice. Return the answer in any order."*
>

---

### 1. **Gathering Requirements**

**1.1 Read the problem out loud.**

1. The interviewer might not share the written version of the problem, so you should be ready to take notes during or right after they provide the problem statement.
2. Rephrase the question and explain it to the interviewer in your own words.
    - *Example: "So I need to find two distinct indices in the array whose values sum to the target."*

**1.2 Ask clarifying questions.**

1. If you don’t understand something, ask about it - or make assumptions and ask the interviewer if they are correct.
2. Examples:
    - *Are there negative numbers in the array?*
    - *What should I return if no pair exists?*
    - *Is the array sorted?*
    - *Can the same number be used twice?*
    - *Do the input parameters fit into memory?* - It might be useful if you got a number as an input parameter and would like to know if integer is enough for this problem.

**1.3 Verify input/output parameters.**

1. You might also suggest your own examples if needed.
2. Example:
    1. `nums` is an array of integers
    2. `target` is an integer
    3. Output is an array or a list of integers as well

---

### 2. **Finding a Solution**

**2.1 Once the requirements are collected, provide at least one solution to the interviewer.**

**2.2 If you have more than one solution in mind, start with the brute force approach and then move to the most optimal one. While explaining your solutions, make quick notes.**

*Example notes:*

- **Approach 1: Brute Force**
    - Steps:
        1. Create two `for` loops and iterate over all possible combinations.
    - TC: O(n²) - double loop through the array.
    - SC: O(1) - no extra storage.
- **Approach 2: Hash Map**
    - Steps:
        1. Create a map.
        2. Store visited numbers in the map so we can check in O(1) if the complement exists.
    - TC: O(n) - one pass through the array.
    - SC: O(n) - dictionary to store numbers and indices.
- **Approach 3: Sorted Array (Two Pointers)**
    - Steps:
        1. Sort the input array.
        2. Use two pointers from start and end.
    - TC: O(n log n) - depends on the sorting approach + single pass.
    - SC: O(n).

**2.3 Ask the interviewer which approach they prefer you to implement.**

---

### 3. **Coding**

1. Before coding, mention the programming language you are going to use.
2. Start implementing the chosen approach (if any).
3. While coding, explain your thought process.
4. Occasionally ask the interviewer if it makes sense. Tell them they can interrupt you if they get lost.
5. Once you are done coding, tell the interviewer that the code is ready for debugging. Ask if they prefer a specific example to test, or if you can choose one yourself.

---

### 4. **Debugging**

1. Once coding is done, go line-by-line like you are a computer executing the program.
2. Comment on your steps.

*Walkthrough example:*

1. `seen = {}`
2. `i = 0 → num = 3 → complement = 3 → not found → store {3: 0}`
3. `i = 1 → num = 2 → complement = 4 → not found → store {3: 0, 2: 1}`
4. `i = 2 → num = 4 → complement = 2 → found → return [1, 2]`

---

### 5. **Wrapping Up**

1. Once debugging is done, tell the interviewer and ask if they want you to debug another example.
2. You can also suggest debugging edge cases.

---

## How to Act as an Interviewer

Being the interviewer in a mock session is just as valuable as being the interviewee. It helps you understand the thought process behind good questions, trains you to evaluate problem-solving skills, and sharpens your ability to give constructive feedback.

### 1. **Prepare Your Question in Advance**

- Choose a problem that fits within the time constraints (usually 30–40 minutes for solving plus discussion). You can also agree with your fellow that you will give two problems during one session, and they should speed things up to provide two workable solutions. This is also a useful practice, as some companies like Meta ask two problems during a one-hour interview.
- Make sure it is **clear, unambiguous, and has at least one optimal solution**.
- Select a difficulty level appropriate for the mock’s purpose - not too easy, not unrealistically hard. The goal is to be able to solve almost any medium-level problem during the session, but if you are very new, it’s worth starting with easy ones first.
- Have **multiple approaches** in mind so you can guide the interviewee if they get stuck.

### 2. **Introduce the Problem Clearly**

- Read the problem out loud or share it in writing (depending on the format).
- Define the input, output, and any constraints (time complexity, memory limits, etc.).
- Be ready to answer clarifying questions without giving away the full solution.

### 3. **Simulate a Real Interview Environment**

- Keep track of time - balance letting them think with moving the session forward. Once the interviewee’s time is up, interrupt the session, share your feedback, and provide the link to the solutions.
- Avoid helping too early; give space for the interviewee to explore their own ideas.
- If they’re stuck for too long, offer **incremental hints** rather than revealing the solution outright.

### 4. **Observe and Take Notes**

- Watch for how they approach the problem, not just the correctness of the solution.
- Pay attention to:
    - Problem understanding and requirement gathering.
    - Approach selection and reasoning.
    - Code structure and clarity.
    - Communication skills.
    - Debugging process.
- Right before the interview, create a text document consisting of three parts:
    - **Timeline** - where you will write down the key points that happen during the mock. The timeline will help you identify where the interviewee got stuck and which areas need to be polished.
    - **Strengths** - highlight what the interviewee did well.
    - **Areas for Development** - note what could be improved.
- **Example:**
    - **Timeline:**
        - 00:00 – Problem introduced
        - 05:00 – Interviewee asks clarifying questions
        - 10:00 – Started coding the first approach
        - 25:00 – Encountered a bug, debugging process begins
        - 35:00 – Completed solution and tested examples
    - **Strengths:**
        - Clear communication of thought process.
        - Asked relevant clarifying questions.
    - **Areas for Development:**
        - Consider edge cases earlier.
        - Optimize approach before coding.

### 5. **Provide Constructive Feedback**

- Start with positives: highlight what they did well.
- Then discuss areas for improvement with **specific examples** from the session.
- Suggest resources, practice strategies, or alternative approaches they could explore.

## Wrapping Up

Coding mock interviews are a powerful tool for growth - whether you’re practicing as an interviewee or taking the interviewer’s role. By approaching mocks intentionally, you not only improve problem-solving, coding, and communication skills, but you also learn how to give and receive constructive feedback.

Remember:

- **As an interviewee**, focus on understanding the problem, exploring multiple approaches, coding clearly, and debugging systematically.
- **As an interviewer**, prepare thoughtful problems, observe carefully, take structured notes, and provide actionable feedback.

Two-way coding mocks create a safe, realistic space to practice under time pressure, simulate real interview scenarios, and strengthen both technical and soft skills. Make mocks a regular part of your preparation, and you’ll build the confidence and experience needed to succeed in high-stakes technical interviews.

Congrats on finishing this part! It’s time to schedule a mock and **leverage** the new knowledge you gained 😉