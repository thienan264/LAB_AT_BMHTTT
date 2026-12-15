import psutil

print ("CPU: ", psutil.cpu_percent(interval=1), "%")
print("Ram: ", psutil.virtual_memory().percent, "%")
