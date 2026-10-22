# Contributions

Briefly describe how each team member has contributed to the project. It goes without saying that every team members should have a good grasp of all parts of the submission.

Arian Norouzi: ex1.1, 1.2, 1.3, 1.4, 2.2, 2.3, 2.4, 2.5, 2.6
Jashman Brar: ex1.4, 2.2, 2.3, 2.4, 2.5, 2.6
Gagandeep Kamboj: ex1.1, 1.2, 2.2, 2.3

# Use of AI tools

Did you use any AI tools for the project? If so, which tools did you use?
Yes, we used ChatGPT to help us understand the scala code syntax.

## Problem 2.6: Bonus

Please specify here how you approached this task, i.e. how do you ensure correctness and how did you optimize the generated code?

We found a C++ library capable of generating all permutations based on a given set of base permutations. We used this to identify all permutations that swap any two bits while keeping the rest unchanged. With these, we constructed a large map that allowed us to swap bits two at a time until the sequence was sorted.

The algorithm is correct because each swap affects only two bits, leaving all others unchanged. Starting from the beginning of the sequence, if a bit is not in its correct position, we use the swap map to bring it to the correct spot. We repeat this process for each bit, ensuring that by the end, all bits are in the correct order.

To optimize the approach, we merged consecutive operations where possible. For instance, if two rotations occurred in sequence, we combined them into a single equivalent operation to reduce the overall number of steps.