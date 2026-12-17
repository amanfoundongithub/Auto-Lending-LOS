# Scripts for utility checks

Initialize the project's virtual environment by using the following command (from the root):

```bash 
cd scripts
python -m venv .venv
```

This will generate a .venv folder in the scripts folder, and this folder is added to `.gitignore` so that the version control does not check for this one.


## System Health

Use the `test_health_check.py` script to test the health of all the services present in the current apps/ directory. 
